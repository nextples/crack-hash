package org.nextples.crackhash.worker.model

data class WorkerTaskSubmissionResponse(
    val requestId: String,
    val taskId: String,
    val status: WorkerTaskSubmissionStatus,
    val errorMessage: String?
) {
    companion object {
        fun accepted(requestId: String, taskId: String): WorkerTaskSubmissionResponse =
            WorkerTaskSubmissionResponse(requestId, taskId, WorkerTaskSubmissionStatus.ACCEPTED, null)
    }
}
