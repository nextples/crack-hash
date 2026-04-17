package org.nextples.crackhash.manager.model

import java.math.BigInteger
import java.util.UUID

data class RequestTask(
    val taskId: UUID,
    val startIndex: BigInteger,
    val endIndex: BigInteger,
    val status: RequestTaskStatus = RequestTaskStatus.CREATED,
    val lastError: String? = null,
    val attemptCount: Int = 0,
) {
    fun markQueued(): RequestTask = copy(status = RequestTaskStatus.QUEUED)

    fun markSuccess(): RequestTask = copy(status = RequestTaskStatus.SUCCESS, lastError = null)

    fun markFailure(errorMessage: String?): RequestTask =
        copy(status = RequestTaskStatus.ERROR, lastError = errorMessage, attemptCount = maxOf(attemptCount, 1))

    fun markDeadLettered(errorMessage: String?, attempts: Int): RequestTask =
        copy(status = RequestTaskStatus.DLQ, lastError = errorMessage, attemptCount = maxOf(attempts, 1))
}
