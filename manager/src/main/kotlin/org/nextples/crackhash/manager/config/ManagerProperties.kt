package org.nextples.crackhash.manager.config

import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotEmpty
import jakarta.validation.constraints.Positive
import org.nextples.crackhash.manager.constant.ManagerConstants.CONFIG_PREFIX
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.validation.annotation.Validated
import java.time.Duration

@ConfigurationProperties(prefix = CONFIG_PREFIX)
@Validated
class ManagerProperties {
    @NotBlank
    lateinit var alphabet: String

    @NotBlank
    lateinit var managerCallbackUrl: String

    @Valid
    val worker: Worker = Worker()

    fun requestTimeout(): Duration = Duration.ofMillis(worker.requestTimeoutMs)

    class Worker {
        @NotEmpty
        var urls: List<String> = emptyList()

        @Positive
        var requestTimeoutMs: Long = 0
    }
}
