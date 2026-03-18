package org.nextples.crackhash.worker.model

data class WorkerTaskResponse(
    val requestId: String,
    val taskId: String,
    val status: WorkerTaskStatus,
    val matches: List<String>,
    val errorMessage: String?
) {
    companion object {
        fun success(requestId: String, taskId: String, matches: List<String>): WorkerTaskResponse =
            WorkerTaskResponse(requestId, taskId, WorkerTaskStatus.SUCCESS, matches, null)

        fun error(requestId: String, taskId: String, errorMessage: String?): WorkerTaskResponse =
            WorkerTaskResponse(requestId, taskId, WorkerTaskStatus.ERROR, emptyList(), errorMessage)
    }
}
