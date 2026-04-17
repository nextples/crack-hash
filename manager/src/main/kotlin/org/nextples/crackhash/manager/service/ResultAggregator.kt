package org.nextples.crackhash.manager.service

import org.nextples.crackhash.manager.constant.ManagerMessages.LOG_ACCEPTED_FAILED_RESULT
import org.nextples.crackhash.manager.constant.ManagerMessages.LOG_ACCEPTED_DLQ_TASK
import org.nextples.crackhash.manager.constant.ManagerMessages.LOG_ACCEPTED_SUCCESS_RESULT
import org.nextples.crackhash.manager.constant.ManagerMessages.LOG_IGNORE_DLQ_TASK
import org.nextples.crackhash.manager.constant.ManagerMessages.LOG_IGNORE_FAILURE_CALLBACK
import org.nextples.crackhash.manager.constant.ManagerMessages.LOG_IGNORE_SUCCESS_CALLBACK
import org.nextples.crackhash.manager.constant.ManagerMessages.LOG_REQUEST_FINISHED
import org.nextples.crackhash.manager.exception.RequestNotFoundException
import org.nextples.crackhash.manager.model.DlqTaskInfo
import org.nextples.crackhash.manager.model.HashStatusResponse
import org.nextples.crackhash.manager.model.RequestContext
import org.nextples.crackhash.manager.model.RequestStatus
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
        val context = getRequestContext(requestId)
        context.initializeTasks(tasks)
        requestStore.save(context)
    }

    @Synchronized
    fun recordTaskQueued(requestId: UUID, taskId: UUID) {
        val context = getRequestContext(requestId)
        if (context.markTaskQueued(taskId)) {
            requestStore.save(context)
            log.info(LOG_TASK_MARKED_QUEUED, requestId, taskId)
        }
    }

    @Synchronized
    fun recordSuccess(requestId: UUID, taskId: UUID, matches: List<String>) {
        val context = getRequestContext(requestId)
        if (context.markTaskSuccess(taskId, matches)) {
            requestStore.save(context)
            log.info(LOG_ACCEPTED_SUCCESS_RESULT, requestId, taskId)
            logIfFinished(context)
        } else {
            log.warn(LOG_IGNORE_SUCCESS_CALLBACK, requestId, taskId)
        }
    }

    @Synchronized
    fun recordFailure(requestId: UUID, taskId: UUID, errorMessage: String?) {
        val context = getRequestContext(requestId)
        if (context.markTaskFailure(taskId, errorMessage)) {
            requestStore.save(context)
            log.error(LOG_ACCEPTED_FAILED_RESULT, requestId, taskId, errorMessage)
            logIfFinished(context)
        } else {
            log.warn(LOG_IGNORE_FAILURE_CALLBACK, requestId, taskId)
        }
    }

    @Synchronized
    fun recordTaskDlq(requestId: UUID, taskId: UUID, errorMessage: String?, attempts: Int) {
        val context = getRequestContext(requestId)
        if (context.markTaskDlq(taskId, errorMessage, attempts)) {
            requestStore.save(context)
            log.error(LOG_ACCEPTED_DLQ_TASK, requestId, taskId, attempts, errorMessage)
            logIfFinished(context)
        } else {
            log.warn(LOG_IGNORE_DLQ_TASK, requestId, taskId)
        }
    }

    @Synchronized
    fun recordFatalError(requestId: UUID, errorMessage: String?) {
        val context = getRequestContext(requestId)
        context.markFatalError(errorMessage)
        requestStore.save(context)
    }

    fun toStatusResponse(requestId: UUID): HashStatusResponse {
        val context = getRequestContext(requestId)
        val matches = context.getSnapshotMatches()
        val data = when (context.status) {
            RequestStatus.IN_PROGRESS -> matches.ifEmpty { null }
            RequestStatus.READY,
            RequestStatus.ERROR,
                -> matches
        }
        return HashStatusResponse(
            status = context.status,
            progress = context.progress,
            data = data,
            dlqTasks = context.getSnapshotDlqTasks().map(DlqTaskInfo::from),
        )
    }

    private fun getRequestContext(requestId: UUID): RequestContext =
        requestStore.find(requestId) ?: throw RequestNotFoundException(requestId)

    private fun logIfFinished(context: RequestContext) {
        if (context.status.isTerminal()) {
            log.info(
                LOG_REQUEST_FINISHED,
                context.requestId,
                context.status,
                context.completedTasks,
                context.failedTasks,
                context.progress,
            )
        }
    }

    private companion object {
        private val log = LoggerFactory.getLogger(ResultAggregator::class.java)
    }
}
