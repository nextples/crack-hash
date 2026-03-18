package org.nextples.crackhash.worker.controller

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.nextples.crackhash.worker.constant.WorkerConstants.TASK_PATH
import org.nextples.crackhash.worker.constant.WorkerConstants.WORKER_TASK_BASE_PATH
import org.nextples.crackhash.worker.constant.WorkerMessages.LOG_RECEIVED_TASK
import org.nextples.crackhash.worker.constant.WorkerMessages.WORKER_API_OPERATION_SUMMARY
import org.nextples.crackhash.worker.constant.WorkerMessages.WORKER_API_TAG_DESCRIPTION
import org.nextples.crackhash.worker.constant.WorkerMessages.WORKER_API_TAG_NAME
import org.nextples.crackhash.worker.model.WorkerTaskRequest
import org.nextples.crackhash.worker.model.WorkerTaskSubmissionResponse
import org.nextples.crackhash.worker.service.WorkerTaskService
import org.slf4j.LoggerFactory
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping(WORKER_TASK_BASE_PATH)
@Tag(name = WORKER_API_TAG_NAME, description = WORKER_API_TAG_DESCRIPTION)
class WorkerTaskController(
    private val workerTaskService: WorkerTaskService,
) {
    @PostMapping(TASK_PATH)
    @Operation(summary = WORKER_API_OPERATION_SUMMARY)
    fun process(@Valid @RequestBody request: WorkerTaskRequest): ResponseEntity<WorkerTaskSubmissionResponse> {
        log.info(LOG_RECEIVED_TASK, request.taskId, request.requestId, request.startIndex, request.endIndex)
        return ResponseEntity
            .accepted()
            .body(workerTaskService.submit(request))
    }

    private companion object {
        private val log = LoggerFactory.getLogger(WorkerTaskController::class.java)
    }
}
