package org.nextples.crackhash.manager.model

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import org.nextples.crackhash.manager.constant.ManagerMessages.REQUEST_ID_REQUIRED
import org.nextples.crackhash.manager.constant.ManagerMessages.STATUS_REQUIRED
import org.nextples.crackhash.manager.constant.ManagerMessages.TASK_ID_REQUIRED

data class WorkerTaskResultCallbackRequest(
    @field:NotBlank(message = REQUEST_ID_REQUIRED)
    val requestId: String,

    @field:NotBlank(message = TASK_ID_REQUIRED)
    val taskId: String,

    @field:NotNull(message = STATUS_REQUIRED)
    val status: WorkerTaskStatus,

    val matches: List<String>?,
    val errorMessage: String?
)
