package org.nextples.crackhash.manager.model

data class HashStatusResponse(
    val status: RequestStatus,
    val progress: Int,
    val data: List<String>?,
    val dlqTasks: List<DlqTaskInfo> = emptyList(),
)
