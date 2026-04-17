package org.nextples.crackhash.manager.repository

import org.nextples.crackhash.manager.model.RequestContext
import org.nextples.crackhash.manager.model.RequestTask
import org.nextples.crackhash.manager.model.RequestTaskStatus
import org.nextples.crackhash.manager.model.RequestStatus
import org.springframework.data.annotation.Id
import org.springframework.data.mongodb.core.mapping.Document
import java.math.BigInteger
import java.util.UUID
import java.util.concurrent.ConcurrentSkipListSet

@Document(collection = "requests")
data class RequestDocument(
    @Id
    val requestId: UUID,
    val hash: String,
    val maxLength: Int,
    val foundWords: Set<String> = emptySet(),
    val tasks: List<RequestTaskDocument> = emptyList(),
    val status: RequestStatus = RequestStatus.IN_PROGRESS,
    val totalTasks: Int = 0,
    val completedTasks: Int = 0,
    val failedTasks: Int = 0,
    val progress: Int = 0,
    val lastError: String? = null
) {
    fun toContext(): RequestContext =
        RequestContext(
            requestId = requestId,
            hash = hash,
            maxLength = maxLength,
            foundWords = ConcurrentSkipListSet(foundWords),
            tasks = tasks
                .map(RequestTaskDocument::toTask)
                .associateByTo(linkedMapOf(), RequestTask::taskId),
            initialStatus = status,
            initialTotalTasks = totalTasks,
            initialCompletedTasks = completedTasks,
            initialFailedTasks = failedTasks,
            initialProgress = progress,
            initialLastError = lastError
        )

    companion object {
        fun from(context: RequestContext): RequestDocument =
            RequestDocument(
                requestId = context.requestId,
                hash = context.hash,
                maxLength = context.maxLength,
                foundWords = context.getSnapshotMatches().toSet(),
                tasks = context.getSnapshotTasks().map(RequestTaskDocument::from),
                status = context.status,
                totalTasks = context.totalTasks,
                completedTasks = context.completedTasks,
                failedTasks = context.failedTasks,
                progress = context.progress,
                lastError = context.lastError
            )
    }
}

data class RequestTaskDocument(
    val taskId: UUID,
    val startIndex: String,
    val endIndex: String,
    val status: RequestTaskStatus,
    val lastError: String?,
    val attemptCount: Int = 0,
) {
    fun toTask(): RequestTask =
        RequestTask(
            taskId = taskId,
            startIndex = BigInteger(startIndex),
            endIndex = BigInteger(endIndex),
            status = status,
            lastError = lastError,
            attemptCount = attemptCount,
        )

    companion object {
        fun from(task: RequestTask): RequestTaskDocument =
            RequestTaskDocument(
                taskId = task.taskId,
                startIndex = task.startIndex.toString(),
                endIndex = task.endIndex.toString(),
                status = task.status,
                lastError = task.lastError,
                attemptCount = task.attemptCount,
            )
    }
}
