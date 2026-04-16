package org.nextples.crackhash.manager.config

import org.nextples.crackhash.manager.constant.ManagerConstants.EXECUTOR_THREAD_PREFIX
import org.springframework.amqp.core.Binding
import org.springframework.amqp.core.BindingBuilder
import org.springframework.amqp.core.DirectExchange
import org.springframework.amqp.core.Queue
import org.springframework.amqp.core.QueueBuilder
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.scheduling.annotation.EnableScheduling
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor
import java.util.concurrent.Executor

@Configuration
@EnableConfigurationProperties(ManagerProperties::class)
@EnableScheduling
class ManagerConfig {
    @Bean
    fun crackHashExecutor(): Executor {
        val threadCount = maxOf(2, Runtime.getRuntime().availableProcessors())
        return ThreadPoolTaskExecutor().apply {
            setThreadNamePrefix(EXECUTOR_THREAD_PREFIX)
            corePoolSize = threadCount
            maxPoolSize = maxOf(threadCount, 16)
            queueCapacity = 1024
            initialize()
        }
    }

    @Bean
    fun workerTaskExchange(properties: ManagerProperties): DirectExchange =
        DirectExchange(properties.rabbitmq.taskExchange, true, false)

    @Bean
    fun workerTaskQueue(properties: ManagerProperties): Queue =
        QueueBuilder.durable(properties.rabbitmq.taskQueue).build()

    @Bean
    fun workerTaskBinding(
        workerTaskQueue: Queue,
        workerTaskExchange: DirectExchange,
        properties: ManagerProperties,
    ): Binding =
        BindingBuilder
            .bind(workerTaskQueue)
            .to(workerTaskExchange)
            .with(properties.rabbitmq.taskRoutingKey)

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
