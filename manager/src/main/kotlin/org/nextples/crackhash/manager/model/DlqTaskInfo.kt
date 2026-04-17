package org.nextples.crackhash.manager.model

data class DlqTaskInfo(
    val taskId: String,
    val startIndex: String,
    val endIndex: String,
    val attempts: Int,
    val errorMessage: String?,
) {
    companion object {
        fun from(task: RequestTask): DlqTaskInfo =
            DlqTaskInfo(
                taskId = task.taskId.toString(),
                startIndex = task.startIndex.toString(),
                endIndex = task.endIndex.toString(),
                attempts = task.attemptCount,
                errorMessage = task.lastError,
            )
    }
}
