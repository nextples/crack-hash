package org.nextples.crackhash.manager.config

import org.springframework.amqp.core.Binding
import org.springframework.amqp.core.BindingBuilder
import org.springframework.amqp.core.DirectExchange
import org.springframework.amqp.core.Queue
import org.springframework.amqp.core.QueueBuilder
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class ManagerTaskQueueConfig {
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
    fun workerTaskRetryExchange(properties: ManagerProperties): DirectExchange =
        DirectExchange(properties.rabbitmq.taskRetryExchange, true, false)

    @Bean
    fun workerTaskRetryQueue(properties: ManagerProperties): Queue =
        QueueBuilder
            .durable(properties.rabbitmq.taskRetryQueue)
            .withArgument("x-message-ttl", properties.rabbitmq.taskRetryDelayMs)
            .withArgument("x-dead-letter-exchange", properties.rabbitmq.taskExchange)
            .withArgument("x-dead-letter-routing-key", properties.rabbitmq.taskRoutingKey)
            .build()

    @Bean
    fun workerTaskRetryBinding(
        workerTaskRetryQueue: Queue,
        workerTaskRetryExchange: DirectExchange,
        properties: ManagerProperties,
    ): Binding =
        BindingBuilder
            .bind(workerTaskRetryQueue)
            .to(workerTaskRetryExchange)
            .with(properties.rabbitmq.taskRetryRoutingKey)

    @Bean
    fun workerTaskDlqExchange(properties: ManagerProperties): DirectExchange =
        DirectExchange(properties.rabbitmq.taskDlqExchange, true, false)

    @Bean
    fun workerTaskDlqQueue(properties: ManagerProperties): Queue =
        QueueBuilder.durable(properties.rabbitmq.taskDlqQueue).build()

    @Bean
    fun workerTaskDlqBinding(
        workerTaskDlqQueue: Queue,
        workerTaskDlqExchange: DirectExchange,
        properties: ManagerProperties,
    ): Binding =
        BindingBuilder
            .bind(workerTaskDlqQueue)
            .to(workerTaskDlqExchange)
            .with(properties.rabbitmq.taskDlqRoutingKey)
}
