package org.nextples.crackhash.worker.config

import org.nextples.crackhash.worker.constant.WorkerConstants.EXECUTOR_THREAD_PREFIX
import org.springframework.amqp.core.Binding
import org.springframework.amqp.core.BindingBuilder
import org.springframework.amqp.core.DirectExchange
import org.springframework.amqp.core.Queue
import org.springframework.amqp.core.QueueBuilder
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor
import java.util.concurrent.Executor

@Configuration
@EnableConfigurationProperties(WorkerProperties::class)
class WorkerConfig {
    @Bean
    fun workerTaskExecutor(properties: WorkerProperties): Executor =
        ThreadPoolTaskExecutor().apply {
            setThreadNamePrefix(EXECUTOR_THREAD_PREFIX)
            corePoolSize = maxOf(2, properties.poolSize)
            maxPoolSize = maxOf(4, properties.poolSize + 4)
            queueCapacity = 10000
            initialize()
        }

    @Bean
    fun workerResultExchange(properties: WorkerProperties): DirectExchange =
        DirectExchange(properties.rabbitmq.resultExchange, true, false)

    @Bean
    fun workerResultQueue(properties: WorkerProperties): Queue =
        QueueBuilder.durable(properties.rabbitmq.resultQueue).build()

    @Bean
    fun workerResultBinding(
        workerResultQueue: Queue,
        workerResultExchange: DirectExchange,
        properties: WorkerProperties,
    ): Binding =
        BindingBuilder
            .bind(workerResultQueue)
            .to(workerResultExchange)
            .with(properties.rabbitmq.resultRoutingKey)
}
