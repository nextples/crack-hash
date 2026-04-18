package org.nextples.crackhash.manager.model

import java.util.UUID

data class RequestDispatchInfo(
    val requestId: UUID,
    val hash: String,
    val maxLength: Int,
    val status: RequestStatus,
)

data class RequestTaskEntry(
    val requestId: UUID,
    val task: RequestTask,
)
