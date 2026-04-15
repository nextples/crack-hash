package org.nextples.crackhash.manager.service

import org.nextples.crackhash.manager.constant.ManagerMessages.DEFAULT_WORKER_FAILURE_MESSAGE
import org.nextples.crackhash.manager.constant.ManagerMessages.LOG_RECEIVED_FAILED_CALLBACK
import org.nextples.crackhash.manager.constant.ManagerMessages.LOG_RECEIVED_SUCCESS_CALLBACK
import org.nextples.crackhash.manager.model.WorkerTaskResultCallbackRequest
import org.nextples.crackhash.manager.model.WorkerTaskStatus
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.util.UUID

@Service
class WorkerResultService(
    private val resultAggregator: ResultAggregator,
) {
    fun acceptResult(request: WorkerTaskResultCallbackRequest) {
        val requestId = UUID.fromString(request.requestId)
        val taskId = UUID.fromString(request.taskId)
        val matches = request.matches ?: emptyList()

        if (request.status == WorkerTaskStatus.SUCCESS) {
            log.info(LOG_RECEIVED_SUCCESS_CALLBACK, requestId, taskId)
            resultAggregator.recordSuccess(requestId, taskId, matches)
        } else {
            val errorMessage = request.errorMessage ?: DEFAULT_WORKER_FAILURE_MESSAGE
            log.error(LOG_RECEIVED_FAILED_CALLBACK, requestId, taskId, errorMessage)
            resultAggregator.recordFailure(requestId, taskId, errorMessage)
        }
    }

    private companion object {
        private val log = LoggerFactory.getLogger(WorkerResultService::class.java)
    }
}
