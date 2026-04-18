package org.nextples.crackhash.manager.service

import org.nextples.crackhash.manager.constant.ManagerMessages.LOG_ACCEPTED_FAILED_RESULT
import org.nextples.crackhash.manager.constant.ManagerMessages.LOG_ACCEPTED_DLQ_TASK
import org.nextples.crackhash.manager.constant.ManagerMessages.LOG_ACCEPTED_SUCCESS_RESULT
import org.nextples.crackhash.manager.constant.ManagerMessages.LOG_IGNORE_DLQ_TASK
import org.nextples.crackhash.manager.constant.ManagerMessages.LOG_IGNORE_FAILURE_RESULT
import org.nextples.crackhash.manager.constant.ManagerMessages.LOG_IGNORE_SUCCESS_RESULT
import org.nextples.crackhash.manager.constant.ManagerMessages.LOG_REQUEST_FINISHED
import org.nextples.crackhash.manager.model.HashStatusResponse
import org.nextples.crackhash.manager.constant.ManagerMessages.LOG_TASK_MARKED_QUEUED
import org.nextples.crackhash.manager.model.RequestTask
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.util.UUID

@Service
class ResultAggregator(
    private val requestStore: RequestStore,
) {
    @Synchronized
    fun initialize(requestId: UUID, tasks: List<RequestTask>) {
        requestStore.initializeTasks(requestId, tasks)
        logIfFinished(requestId)
    }

    @Synchronized
    fun recordTaskQueued(requestId: UUID, taskId: UUID) {
        if (requestStore.markTaskQueued(requestId, taskId)) {
            log.info(LOG_TASK_MARKED_QUEUED, requestId, taskId)
        }
    }

    @Synchronized
    fun recordSuccess(requestId: UUID, taskId: UUID, matches: List<String>) {
        if (requestStore.recordTaskSuccess(requestId, taskId, matches)) {
            log.info(LOG_ACCEPTED_SUCCESS_RESULT, requestId, taskId)
            logIfFinished(requestId)
        } else {
            log.debug(LOG_IGNORE_SUCCESS_RESULT, requestId, taskId)
        }
    }

    @Synchronized
    fun recordFailure(requestId: UUID, taskId: UUID, errorMessage: String?) {
        if (requestStore.recordTaskFailure(requestId, taskId, errorMessage)) {
            log.error(LOG_ACCEPTED_FAILED_RESULT, requestId, taskId, errorMessage)
            logIfFinished(requestId)
        } else {
            log.debug(LOG_IGNORE_FAILURE_RESULT, requestId, taskId)
        }
    }

    @Synchronized
    fun recordTaskDlq(requestId: UUID, taskId: UUID, errorMessage: String?, attempts: Int) {
        if (requestStore.recordTaskDlq(requestId, taskId, errorMessage, attempts)) {
            log.error(LOG_ACCEPTED_DLQ_TASK, requestId, taskId, attempts, errorMessage)
            logIfFinished(requestId)
        } else {
            log.debug(LOG_IGNORE_DLQ_TASK, requestId, taskId)
        }
    }

    @Synchronized
    fun recordFatalError(requestId: UUID, errorMessage: String?) {
        requestStore.markFatalError(requestId, errorMessage)
    }

    fun toStatusResponse(requestId: UUID): HashStatusResponse = requestStore.toStatusResponse(requestId)

    private fun logIfFinished(requestId: UUID) {
        val summary = requestStore.getSummary(requestId)
        if (summary.status.isTerminal()) {
            log.info(
                LOG_REQUEST_FINISHED,
                requestId,
                summary.status,
                summary.completedTasks,
                summary.failedTasks,
                summary.progress,
            )
        }
    }

    private companion object {
        private val log = LoggerFactory.getLogger(ResultAggregator::class.java)
    }
}
