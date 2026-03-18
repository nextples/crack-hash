package org.nextples.crackhash.manager.service

import org.nextples.crackhash.manager.config.ManagerProperties
import org.nextples.crackhash.manager.constant.ManagerMessages.LOG_CREATED_REQUEST
import org.nextples.crackhash.manager.constant.ManagerMessages.LOG_REQUEST_COMPLETED_WITHOUT_TASKS
import org.nextples.crackhash.manager.constant.ManagerMessages.LOG_REQUEST_FAILED_BEFORE_DISPATCH
import org.nextples.crackhash.manager.constant.ManagerMessages.LOG_START_PROCESSING
import org.nextples.crackhash.manager.constant.ManagerMessages.NO_WORKER_URLS_CONFIGURED
import org.nextples.crackhash.manager.model.HashCrackRequest
import org.nextples.crackhash.manager.model.HashStatusResponse
import org.nextples.crackhash.manager.model.RequestContext
import org.nextples.crackhash.manager.model.TaskAssignment
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.util.*
import java.util.concurrent.Executor

@Service
class RequestService(
    private val requestStore: RequestStore,
    private val taskPlanner: TaskPlanner,
    private val workerDispatchService: WorkerDispatchService,
    private val resultAggregator: ResultAggregator,
    private val properties: ManagerProperties,
    private val crackHashExecutor: Executor
) {
    fun create(request: HashCrackRequest): UUID {
        val requestId = UUID.randomUUID()
        val context = RequestContext(
            requestId = requestId,
            hash = request.hash.lowercase(),
            maxLength = request.maxLength
        )
        requestStore.save(context)
        log.info(LOG_CREATED_REQUEST, requestId, context.hash, context.maxLength)
        crackHashExecutor.execute { process(context) }
        return requestId
    }

    fun getStatus(requestId: UUID): HashStatusResponse = resultAggregator.toStatusResponse(requestId)

    private fun process(context: RequestContext) {
        log.info(LOG_START_PROCESSING, context.requestId)
        try {
            val workerUrls = properties.getActiveWorkerUrls()
            if (workerUrls.isEmpty()) {
                log.error(NO_WORKER_URLS_CONFIGURED)
                resultAggregator.recordFatalError(context.requestId, NO_WORKER_URLS_CONFIGURED)
                return
            }

            val assignments = taskPlanner.planTasks(
                requestId = context.requestId,
                alphabet = properties.alphabet,
                maxLength = context.maxLength,
                workerUrls = workerUrls,
            )
            resultAggregator.initialize(context.requestId, assignments.map(TaskAssignment::taskId))
            if (assignments.isEmpty()) {
                log.info(LOG_REQUEST_COMPLETED_WITHOUT_TASKS, context.requestId)
                return
            }

            workerDispatchService.dispatch(context, assignments)
        } catch (exception: Exception) {
            log.error(LOG_REQUEST_FAILED_BEFORE_DISPATCH, context.requestId, exception)
            resultAggregator.recordFatalError(context.requestId, exception.message)
        }
    }

    private companion object {
        private val log = LoggerFactory.getLogger(RequestService::class.java)
    }
}
