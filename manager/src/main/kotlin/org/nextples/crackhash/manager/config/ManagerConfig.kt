package org.nextples.crackhash.manager.config

import io.netty.channel.ChannelOption
import org.nextples.crackhash.manager.constant.ManagerConstants.EXECUTOR_THREAD_PREFIX
import org.springframework.amqp.core.Binding
import org.springframework.amqp.core.BindingBuilder
import org.springframework.amqp.core.DirectExchange
import org.springframework.amqp.core.Queue
import org.springframework.amqp.core.QueueBuilder
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.client.reactive.ReactorClientHttpConnector
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor
import org.springframework.web.reactive.function.client.WebClient
import reactor.netty.http.client.HttpClient
import java.util.concurrent.Executor

@Configuration
@EnableConfigurationProperties(ManagerProperties::class)
class ManagerConfig {
    @Bean
    fun crackHashExecutor(properties: ManagerProperties): Executor {
        val workerCount = maxOf(1, properties.getActiveWorkerCount())
        return ThreadPoolTaskExecutor().apply {
            setThreadNamePrefix(EXECUTOR_THREAD_PREFIX)
            corePoolSize = workerCount
            maxPoolSize = maxOf(workerCount, 16)
            queueCapacity = 1024
            initialize()
        }
    }

    @Bean
    fun workerWebClient(builder: WebClient.Builder, properties: ManagerProperties): WebClient {
        val timeout = properties.getRequestTimeout()
        val httpClient = HttpClient
            .create()
            .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, Math.toIntExact(timeout.toMillis()))
            .responseTimeout(timeout)
        return builder.clientConnector(ReactorClientHttpConnector(httpClient)).build()
    }

    @Bean
    fun workerResultExchange(properties: ManagerProperties): DirectExchange =
        DirectExchange(properties.rabbitmq.resultExchange, true, false)

    @Bean
    fun workerResultQueue(properties: ManagerProperties): Queue =
        QueueBuilder.durable(properties.rabbitmq.resultQueue).build()

    @Bean
    fun workerResultBinding(
        workerResultQueue: Queue,
        workerResultExchange: DirectExchange,
        properties: ManagerProperties,
    ): Binding =
        BindingBuilder
            .bind(workerResultQueue)
            .to(workerResultExchange)
            .with(properties.rabbitmq.resultRoutingKey)
}
