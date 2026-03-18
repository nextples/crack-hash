package org.nextples.crackhash.manager.model

data class WorkerTaskRequest(
    val requestId: String,
    val taskId: String,
    val hash: String,
    val alphabet: String,
    val maxLength: Int,
    val callbackUrl: String,
    val startIndex: String,
    val endIndex: String
) {
    companion object {
        fun from(
            context: RequestContext,
            assignment: TaskAssignment,
            alphabet: String,
            callbackUrl: String
        ): WorkerTaskRequest =
            WorkerTaskRequest(
                requestId = context.requestId.toString(),
                taskId = assignment.taskId.toString(),
                hash = context.hash,
                alphabet = alphabet,
                maxLength = context.maxLength,
                callbackUrl = callbackUrl,
                startIndex = assignment.startIndex.toString(),
                endIndex = assignment.endIndex.toString(),
            )
    }
}
