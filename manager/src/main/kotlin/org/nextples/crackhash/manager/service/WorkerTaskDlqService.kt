package org.nextples.crackhash.manager.service

import org.nextples.crackhash.manager.constant.ManagerMessages.LOG_RECEIVED_DLQ_TASK
import org.nextples.crackhash.manager.model.WorkerTaskRequest
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.util.UUID

@Service
class WorkerTaskDlqService(
    private val resultAggregator: ResultAggregator,
) {
    fun acceptDeadLetteredTask(request: WorkerTaskRequest, attempts: Int, errorMessage: String?) {
        val requestId = UUID.fromString(request.requestId)
        val taskId = UUID.fromString(request.taskId)
        log.error(LOG_RECEIVED_DLQ_TASK, requestId, taskId, attempts, errorMessage)
        resultAggregator.recordTaskDlq(requestId, taskId, errorMessage, attempts)
    }

    private companion object {
        private val log = LoggerFactory.getLogger(WorkerTaskDlqService::class.java)
    }
}
