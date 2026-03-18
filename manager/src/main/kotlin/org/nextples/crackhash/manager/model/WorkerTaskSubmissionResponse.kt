package org.nextples.crackhash.manager.model

data class WorkerTaskSubmissionResponse(
    val requestId: String,
    val taskId: String,
    val status: WorkerTaskSubmissionStatus,
    val errorMessage: String?
) {
    fun isAccepted(): Boolean = status == WorkerTaskSubmissionStatus.ACCEPTED
}
