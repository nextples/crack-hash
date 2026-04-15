package org.nextples.crackhash.worker.messaging

import com.fasterxml.jackson.databind.ObjectMapper
import org.nextples.crackhash.worker.config.WorkerProperties
import org.nextples.crackhash.worker.constant.WorkerMessages.RESULT_PUBLISH_FAILED_TEMPLATE
import org.nextples.crackhash.worker.constant.WorkerMessages.LOG_PUBLISHED_RESULT
import org.nextples.crackhash.worker.model.WorkerTaskResponse
import org.slf4j.LoggerFactory
import org.springframework.amqp.AmqpException
import org.springframework.amqp.core.MessageDeliveryMode
import org.springframework.amqp.rabbit.core.RabbitTemplate
import org.springframework.stereotype.Component

@Component
class WorkerResultPublisher(
    private val rabbitTemplate: RabbitTemplate,
    private val objectMapper: ObjectMapper,
    private val properties: WorkerProperties
) {
    fun publish(response: WorkerTaskResponse) {
        val message = objectMapper.writeValueAsString(response)
        try {
            rabbitTemplate.convertAndSend(
                properties.rabbitmq.resultExchange,
                properties.rabbitmq.resultRoutingKey,
                message,
            ) { amqpMessage ->
                amqpMessage.messageProperties.deliveryMode = MessageDeliveryMode.PERSISTENT
                amqpMessage
            }
            log.info(LOG_PUBLISHED_RESULT, response.requestId, response.taskId, properties.rabbitmq.resultQueue)
        } catch (exception: AmqpException) {
            throw IllegalStateException(RESULT_PUBLISH_FAILED_TEMPLATE.format(exception.message), exception)
        }
    }

    private companion object {
        private val log = LoggerFactory.getLogger(WorkerResultPublisher::class.java)
    }
}
