package org.nextples.crackhash.manager.repository.entity

import org.nextples.crackhash.manager.model.RequestTask
import org.nextples.crackhash.manager.model.RequestTaskStatus
import org.springframework.data.annotation.Id
import org.springframework.data.mongodb.core.index.CompoundIndex
import org.springframework.data.mongodb.core.index.CompoundIndexes
import org.springframework.data.mongodb.core.index.Indexed
import org.springframework.data.mongodb.core.mapping.Document
import java.math.BigInteger
import java.util.UUID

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