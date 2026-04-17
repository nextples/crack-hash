package org.nextples.crackhash.manager.config

import org.springframework.amqp.core.Binding
import org.springframework.amqp.core.BindingBuilder
import org.springframework.amqp.core.DirectExchange
import org.springframework.amqp.core.Queue
import org.springframework.amqp.core.QueueBuilder
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class ManagerResultQueueConfig {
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
