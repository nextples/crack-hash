package org.nextples.crackhash.worker.model

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Positive
import org.nextples.crackhash.worker.constant.WorkerConstants.HASH_REGEX
import org.nextples.crackhash.worker.constant.WorkerConstants.NON_NEGATIVE_INTEGER_REGEX
import org.nextples.crackhash.worker.constant.WorkerMessages.ALPHABET_REQUIRED
import org.nextples.crackhash.worker.constant.WorkerMessages.CALLBACK_URL_REQUIRED
import org.nextples.crackhash.worker.constant.WorkerMessages.END_INDEX_VALIDATION_MESSAGE
import org.nextples.crackhash.worker.constant.WorkerMessages.HASH_VALIDATION_MESSAGE
import org.nextples.crackhash.worker.constant.WorkerMessages.MAX_LENGTH_VALIDATION_MESSAGE
import org.nextples.crackhash.worker.constant.WorkerMessages.REQUEST_ID_REQUIRED
import org.nextples.crackhash.worker.constant.WorkerMessages.START_INDEX_VALIDATION_MESSAGE
import org.nextples.crackhash.worker.constant.WorkerMessages.TASK_ID_REQUIRED

data class WorkerTaskRequest(
    @field:NotBlank(message = REQUEST_ID_REQUIRED)
    val requestId: String,

    @field:NotBlank(message = TASK_ID_REQUIRED)
    val taskId: String,

    @field:NotBlank
    @field:Pattern(regexp = HASH_REGEX, message = HASH_VALIDATION_MESSAGE)
    val hash: String,

    @field:NotBlank(message = ALPHABET_REQUIRED)
    val alphabet: String,

    @field:Positive(message = MAX_LENGTH_VALIDATION_MESSAGE)
    val maxLength: Int,

    @field:NotBlank(message = CALLBACK_URL_REQUIRED)
    val callbackUrl: String,

    @field:NotBlank
    @field:Pattern(regexp = NON_NEGATIVE_INTEGER_REGEX, message = START_INDEX_VALIDATION_MESSAGE)
    val startIndex: String,

    @field:NotBlank
    @field:Pattern(regexp = NON_NEGATIVE_INTEGER_REGEX, message = END_INDEX_VALIDATION_MESSAGE)
    val endIndex: String
)
