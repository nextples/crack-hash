package org.nextples.crackhash.worker.config

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Positive
import org.nextples.crackhash.worker.constant.WorkerConstants.CONFIG_PREFIX
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.validation.annotation.Validated

@ConfigurationProperties(prefix = CONFIG_PREFIX)
@Validated
class WorkerProperties {
    @NotBlank
    lateinit var alphabet: String

    @Positive
    var managerCallbackTimeoutMs: Long = 0

    @Positive
    var poolSize: Int = 0
}
