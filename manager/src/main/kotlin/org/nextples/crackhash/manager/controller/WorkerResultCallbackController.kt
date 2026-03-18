package org.nextples.crackhash.manager.controller

import jakarta.validation.Valid
import org.nextples.crackhash.manager.constant.ManagerConstants.MANAGER_CALLBACK_BASE_PATH
import org.nextples.crackhash.manager.constant.ManagerConstants.RESULT_PATH
import org.nextples.crackhash.manager.constant.ManagerMessages.DEFAULT_WORKER_FAILURE_MESSAGE
import org.nextples.crackhash.manager.constant.ManagerMessages.LOG_RECEIVED_FAILED_CALLBACK
import org.nextples.crackhash.manager.constant.ManagerMessages.LOG_RECEIVED_SUCCESS_CALLBACK
import org.nextples.crackhash.manager.model.WorkerTaskResultCallbackRequest
import org.nextples.crackhash.manager.model.WorkerTaskStatus
import org.nextples.crackhash.manager.service.ResultAggregator
import org.slf4j.LoggerFactory
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping(MANAGER_CALLBACK_BASE_PATH)
class WorkerResultCallbackController(
    private val resultAggregator: ResultAggregator
) {
    @PostMapping(RESULT_PATH)
    fun acceptResult(@Valid @RequestBody request: WorkerTaskResultCallbackRequest): ResponseEntity<Void> {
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

        return ResponseEntity.accepted().build()
    }

    private companion object {
        private val log = LoggerFactory.getLogger(WorkerResultCallbackController::class.java)
    }
}
