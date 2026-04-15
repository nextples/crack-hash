package org.nextples.crackhash.manager.service

import org.nextples.crackhash.manager.config.ManagerProperties
import org.nextples.crackhash.manager.constant.ManagerMessages.NO_WORKER_URLS_CONFIGURED
import org.nextples.crackhash.manager.model.RequestContext
import org.nextples.crackhash.manager.model.RequestStatus
import org.nextples.crackhash.manager.model.TaskAssignment
import org.slf4j.LoggerFactory
import org.springframework.boot.context.event.ApplicationReadyEvent
import org.springframework.context.event.EventListener
import org.springframework.stereotype.Service
import java.util.concurrent.Executor

@Service
class RequestRecoveryService(
    private val requestStore: RequestStore,
    private val taskPlanner: TaskPlanner,
    private val resultAggregator: ResultAggregator,
    private val workerDispatchService: WorkerDispatchService,
    private val properties: ManagerProperties,
    private val crackHashExecutor: Executor,
) {
    @EventListener(ApplicationReadyEvent::class)
    fun recoverInProgressRequests() {
        val contexts = requestStore.findByStatus(RequestStatus.IN_PROGRESS)
        if (contexts.isEmpty()) {
            return
        }

        log.info("Recovering {} in-progress request(s) from database", contexts.size)
        contexts.forEach { context ->
            crackHashExecutor.execute { recover(context) }
        }
    }

    private fun recover(context: RequestContext) {
        try {
            val assignments = context.getSnapshotPendingTaskAssignments().ifEmpty {
                planAssignments(context)
            }

            if (assignments.isEmpty()) {
                log.info("Recovered request {} has no pending worker tasks", context.requestId)
                return
            }

            log.info("Redispatching {} pending task(s) for recovered request {}", assignments.size, context.requestId)
            workerDispatchService.dispatch(context, assignments)
        } catch (exception: Exception) {
            log.error("Failed to recover request {}", context.requestId, exception)
            resultAggregator.recordFatalError(context.requestId, exception.message)
        }
    }

    private fun planAssignments(context: RequestContext): List<TaskAssignment> {
        val workerUrls = properties.getActiveWorkerUrls()
        if (workerUrls.isEmpty()) {
            resultAggregator.recordFatalError(context.requestId, NO_WORKER_URLS_CONFIGURED)
            return emptyList()
        }

        val assignments = taskPlanner.planTasks(
            requestId = context.requestId,
            alphabet = properties.alphabet,
            maxLength = context.maxLength,
            workerUrls = workerUrls
        )
        resultAggregator.initialize(context.requestId, assignments)
        return assignments
    }

    private companion object {
        private val log = LoggerFactory.getLogger(RequestRecoveryService::class.java)
    }
}
