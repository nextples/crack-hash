package org.nextples.crackhash.manager.service

import org.nextples.crackhash.manager.constant.ManagerMessages.LOG_REQUEST_RETRY_SCAN_FINISHED
import org.nextples.crackhash.manager.constant.ManagerMessages.LOG_REQUEST_RETRY_SCAN_STARTED
import org.nextples.crackhash.manager.model.RequestStatus
import org.nextples.crackhash.manager.model.RequestTask
import org.nextples.crackhash.manager.model.RequestTaskEntry
import org.slf4j.LoggerFactory
import org.springframework.boot.context.event.ApplicationReadyEvent
import org.springframework.context.event.EventListener
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import java.util.UUID
import java.util.concurrent.Executor

@Service
class TaskRecoveryService(
    private val requestStore: RequestStore,
    private val workerDispatchService: WorkerDispatchService,
    private val crackHashExecutor: Executor,
) {
    @EventListener(ApplicationReadyEvent::class)
    fun recoverOnStartup() {
        retryPendingPublishes()
    }

    @Scheduled(fixedDelayString = "\${crackhash.rabbitmq.retry-interval-ms}")
    fun retryPendingPublishes() {
        log.info(LOG_REQUEST_RETRY_SCAN_STARTED)
        requestStore.findCreatedTasks()
            .groupBy(RequestTaskEntry::requestId)
            .forEach { (requestId, entries) ->
                crackHashExecutor.execute { recover(requestId, entries.map(RequestTaskEntry::task)) }
            }
        log.info(LOG_REQUEST_RETRY_SCAN_FINISHED)
    }

    private fun recover(requestId: UUID, tasks: List<RequestTask>) {
        if (tasks.isEmpty()) {
            return
        }

        try {
            val request = requestStore.findDispatchInfo(requestId)
            if (request == null || request.status != RequestStatus.IN_PROGRESS) {
                return
            }

            workerDispatchService.dispatch(request, tasks)
        } catch (exception: Exception) {
            log.error("Failed to retry unpublished tasks for request {}", requestId, exception)
        }
    }

    private companion object {
        private val log = LoggerFactory.getLogger(TaskRecoveryService::class.java)
    }
}
