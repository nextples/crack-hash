package org.nextples.crackhash.manager.repository

import org.nextples.crackhash.manager.model.RequestContext
import org.nextples.crackhash.manager.model.RequestDispatchInfo
import org.nextples.crackhash.manager.model.RequestTask
import org.nextples.crackhash.manager.model.RequestTaskStatus
import org.nextples.crackhash.manager.model.RequestStatus
import org.springframework.data.annotation.Id
import org.springframework.data.mongodb.core.index.CompoundIndex
import org.springframework.data.mongodb.core.index.CompoundIndexes
import org.springframework.data.mongodb.core.index.Indexed
import org.springframework.data.mongodb.core.mapping.Document
import java.math.BigInteger
import java.util.UUID

@Document(collection = "requests")
data class RequestDocument(
    @Id
    val requestId: UUID,
    val hash: String,
    val maxLength: Int,
    val foundWords: Set<String> = emptySet(),
    @Indexed
    val status: RequestStatus = RequestStatus.IN_PROGRESS,
    val totalTasks: Int = 0,
    val completedTasks: Int = 0,
    val failedTasks: Int = 0,
    val progress: Int = 0,
    val lastError: String? = null
) {
    fun toDispatchInfo(): RequestDispatchInfo =
        RequestDispatchInfo(
            requestId = requestId,
            hash = hash,
            maxLength = maxLength,
            status = status,
        )

    fun recalculateState(): RequestDocument {
        val nextProgress = if (totalTasks <= 0) {
            100
        } else {
            ((completedTasks + failedTasks) * 100) / totalTasks
        }
        val nextStatus = when {
            totalTasks <= 0 -> if (failedTasks > 0) RequestStatus.ERROR else RequestStatus.READY
            completedTasks + failedTasks == totalTasks -> if (failedTasks > 0) RequestStatus.ERROR else RequestStatus.READY
            failedTasks > 0 -> RequestStatus.ERROR
            else -> RequestStatus.IN_PROGRESS
        }
        return copy(status = nextStatus, progress = nextProgress)
    }

    companion object {
        fun from(context: RequestContext): RequestDocument =
            RequestDocument(
                requestId = context.requestId,
                hash = context.hash,
                maxLength = context.maxLength,
                foundWords = context.getSnapshotMatches().toSet(),
                status = context.status,
                totalTasks = context.totalTasks,
                completedTasks = context.completedTasks,
                failedTasks = context.failedTasks,
                progress = context.progress,
                lastError = context.lastError
            )
    }
}

@Document(collection = "request_tasks")
@CompoundIndexes(
    CompoundIndex(name = "request_tasks_request_status_idx", def = "{'requestId': 1, 'status': 1}"),
)
data class RequestTaskDocument(
    @Id
    val taskId: UUID,
    @Indexed
    val requestId: UUID,
    val startIndex: String,
    val endIndex: String,
    @Indexed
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
        fun from(requestId: UUID, task: RequestTask): RequestTaskDocument =
            RequestTaskDocument(
                taskId = task.taskId,
                requestId = requestId,
                startIndex = task.startIndex.toString(),
                endIndex = task.endIndex.toString(),
                status = task.status,
                lastError = task.lastError,
                attemptCount = task.attemptCount,
            )
    }
}
