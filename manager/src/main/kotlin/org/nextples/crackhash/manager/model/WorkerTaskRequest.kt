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
            context: RequestContext,
            task: RequestTask,
            alphabet: String,
        ): WorkerTaskRequest =
            WorkerTaskRequest(
                requestId = context.requestId.toString(),
                taskId = task.taskId.toString(),
                hash = context.hash,
                alphabet = alphabet,
                maxLength = context.maxLength,
                startIndex = task.startIndex.toString(),
                endIndex = task.endIndex.toString(),
            )
    }
}
