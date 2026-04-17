package org.nextples.crackhash.manager.config

import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Positive
import org.nextples.crackhash.manager.constant.ManagerConstants.CONFIG_PREFIX
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.validation.annotation.Validated

@ConfigurationProperties(prefix = CONFIG_PREFIX)
@Validated
class ManagerProperties {
    @NotBlank
    lateinit var alphabet: String

    @Valid
    val worker: Worker = Worker()

    @Valid
    val rabbitmq: Rabbitmq = Rabbitmq()

    @Valid
    val mongodb: Mongodb = Mongodb()

    class Worker {
        @Positive
        var taskChunkSize: Long = 10_000
    }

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
        var retryIntervalMs: Long = 5_000

        @Positive
        var taskRetryDelayMs: Long = 5_000
    }

    class Mongodb {
        @Positive
        var replicationTimeoutMs: Long = 15_000
    }
}
