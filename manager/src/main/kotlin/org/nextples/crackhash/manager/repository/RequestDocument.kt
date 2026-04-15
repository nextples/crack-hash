package org.nextples.crackhash.manager.repository

import org.nextples.crackhash.manager.model.RequestContext
import org.nextples.crackhash.manager.model.RequestStatus
import org.nextples.crackhash.manager.model.TaskAssignment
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
    val assignedTaskIds: Set<UUID> = emptySet(),
    val finishedTaskIds: Set<UUID> = emptySet(),
    val taskAssignments: List<TaskAssignmentDocument> = emptyList(),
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
            assignedTaskIds = assignedTaskIds.toHashSet(),
            finishedTaskIds = finishedTaskIds.toHashSet(),
            taskAssignments = taskAssignments
                .map(TaskAssignmentDocument::toAssignment)
                .associateByTo(linkedMapOf(), TaskAssignment::taskId),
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
                assignedTaskIds = context.getSnapshotAssignedTaskIds(),
                finishedTaskIds = context.getSnapshotFinishedTaskIds(),
                taskAssignments = context.getSnapshotTaskAssignments().map(TaskAssignmentDocument::from),
                status = context.status,
                totalTasks = context.totalTasks,
                completedTasks = context.completedTasks,
                failedTasks = context.failedTasks,
                progress = context.progress,
                lastError = context.lastError
            )
    }
}

data class TaskAssignmentDocument(
    val taskId: UUID,
    val workerUrl: String,
    val startIndex: String,
    val endIndex: String
) {
    fun toAssignment(): TaskAssignment =
        TaskAssignment(
            taskId = taskId,
            workerUrl = workerUrl,
            startIndex = BigInteger(startIndex),
            endIndex = BigInteger(endIndex)
        )

    companion object {
        fun from(assignment: TaskAssignment): TaskAssignmentDocument =
            TaskAssignmentDocument(
                taskId = assignment.taskId,
                workerUrl = assignment.workerUrl,
                startIndex = assignment.startIndex.toString(),
                endIndex = assignment.endIndex.toString()
            )
    }
}
