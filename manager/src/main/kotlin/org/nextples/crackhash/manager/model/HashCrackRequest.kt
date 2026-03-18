package org.nextples.crackhash.manager.model

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Positive
import org.nextples.crackhash.manager.constant.ManagerConstants.HASH_REGEX
import org.nextples.crackhash.manager.constant.ManagerMessages.HASH_VALIDATION_MESSAGE
import org.nextples.crackhash.manager.constant.ManagerMessages.MAX_LENGTH_VALIDATION_MESSAGE

data class HashCrackRequest(
    @field:NotBlank
    @field:Pattern(regexp = HASH_REGEX, message = HASH_VALIDATION_MESSAGE)
    val hash: String,

    @field:Positive(message = MAX_LENGTH_VALIDATION_MESSAGE)
    val maxLength: Int
)
