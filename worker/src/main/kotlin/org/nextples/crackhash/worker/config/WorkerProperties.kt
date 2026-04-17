package org.nextples.crackhash.worker.config

import jakarta.validation.Valid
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
    var poolSize: Int = 0

    @Valid
    val rabbitmq: Rabbitmq = Rabbitmq()

    class Rabbitmq {
        @NotBlank
        lateinit var taskExchange: String

        @NotBlank
        lateinit var taskQueue: String

        @NotBlank
        lateinit var taskRoutingKey: String

        @NotBlank
        lateinit var taskRetryExchange: String

        @NotBlank
        lateinit var taskRetryQueue: String

        @NotBlank
        lateinit var taskRetryRoutingKey: String

        @NotBlank
        lateinit var taskDlqExchange: String

        @NotBlank
        lateinit var taskDlqQueue: String

        @NotBlank
        lateinit var taskDlqRoutingKey: String

        @NotBlank
        lateinit var resultExchange: String

        @NotBlank
        lateinit var resultQueue: String

        @NotBlank
        lateinit var resultRoutingKey: String

        @Positive
        var taskRetryDelayMs: Long = 5_000

        @Positive
        var taskMaxAttempts: Int = 3
    }
}
