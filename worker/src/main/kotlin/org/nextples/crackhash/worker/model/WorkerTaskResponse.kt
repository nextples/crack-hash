package org.nextples.crackhash.worker.model

data class WorkerTaskResponse(
    val requestId: String,
    val taskId: String,
    val status: WorkerTaskStatus,
    val matches: List<String>,
    val errorMessage: String?
)
