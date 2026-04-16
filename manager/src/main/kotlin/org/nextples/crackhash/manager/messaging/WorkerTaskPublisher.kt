package org.nextples.crackhash.manager.messaging

import com.fasterxml.jackson.databind.ObjectMapper
import org.nextples.crackhash.manager.config.ManagerProperties
import org.nextples.crackhash.manager.model.WorkerTaskRequest
import org.springframework.amqp.core.MessageDeliveryMode
import org.springframework.amqp.rabbit.core.RabbitTemplate
import org.springframework.stereotype.Component

@Component
class WorkerTaskPublisher(
    private val rabbitTemplate: RabbitTemplate,
    private val objectMapper: ObjectMapper,
    private val properties: ManagerProperties,
) {
    fun publish(request: WorkerTaskRequest) {
        val message = objectMapper.writeValueAsString(request)
        rabbitTemplate.convertAndSend(
            properties.rabbitmq.taskExchange,
            properties.rabbitmq.taskRoutingKey,
            message,
        ) { amqpMessage ->
            amqpMessage.messageProperties.deliveryMode = MessageDeliveryMode.PERSISTENT
            amqpMessage
        }
    }
}
