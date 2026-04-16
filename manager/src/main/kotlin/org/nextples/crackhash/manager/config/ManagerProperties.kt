package org.nextples.crackhash.manager.config

import jakarta.validation.Valid
import jakarta.validation.constraints.AssertTrue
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

    @Valid
    val worker: Worker = Worker()

    @Valid
    val rabbitmq: Rabbitmq = Rabbitmq()

    @Valid
    val mongodb: Mongodb = Mongodb()

    fun getRequestTimeout(): Duration = Duration.ofMillis(worker.requestTimeoutMs)

    fun getActiveWorkerUrls(): List<String> = worker.activeUrls()

    fun getActiveWorkerCount(): Int = getActiveWorkerUrls().size

    class Worker {
        @NotEmpty
        var urls: List<String> = emptyList()

        @Positive
        var count: Int? = null

        @Positive
        var taskChunkSize: Long = 10_000

        @Positive
        var requestTimeoutMs: Long = 0

        fun activeUrls(): List<String> = urls.take(count ?: urls.size)

        @AssertTrue(message = "worker.count must not exceed the number of configured worker.urls")
        fun isCountWithinConfiguredUrls(): Boolean = count == null || count!! <= urls.size
    }

    class Rabbitmq {
        @NotBlank
        lateinit var resultExchange: String

        @NotBlank
        lateinit var resultQueue: String

        @NotBlank
        lateinit var resultRoutingKey: String
    }

    class Mongodb {
        @Positive
        var replicationTimeoutMs: Long = 15_000
    }
}
