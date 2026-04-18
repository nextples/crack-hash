package org.nextples.crackhash.manager.model

data class WorkerTaskRequest(
    val requestId: String,
    val taskId: String,
    val hash: String,
    val alphabet: String,
    val maxLength: Int,
    val startIndex: String,
    val endIndex: String
) {
    companion object {
        fun from(
            requestInfo: RequestDispatchInfo,
            task: RequestTask,
            alphabet: String,
        ): WorkerTaskRequest =
            WorkerTaskRequest(
                requestId = requestInfo.requestId.toString(),
                taskId = task.taskId.toString(),
                hash = requestInfo.hash,
                alphabet = alphabet,
                maxLength = requestInfo.maxLength,
                startIndex = task.startIndex.toString(),
                endIndex = task.endIndex.toString(),
            )
    }
}
