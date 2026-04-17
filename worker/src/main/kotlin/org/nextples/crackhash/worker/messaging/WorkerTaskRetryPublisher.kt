package org.nextples.crackhash.worker.messaging

import org.nextples.crackhash.worker.config.WorkerProperties
import org.nextples.crackhash.worker.constant.WorkerConstants.RETRY_COUNT_HEADER
import org.nextples.crackhash.worker.constant.WorkerMessages.LOG_PUBLISHED_RETRY
import org.nextples.crackhash.worker.constant.WorkerMessages.TASK_RETRY_PUBLISH_FAILED_TEMPLATE
import org.slf4j.LoggerFactory
import org.springframework.amqp.AmqpException
import org.springframework.amqp.core.Message
import org.springframework.amqp.core.MessageDeliveryMode
import org.springframework.amqp.core.MessageProperties
import org.springframework.amqp.rabbit.core.RabbitTemplate
import org.springframework.stereotype.Component

@Component
class WorkerTaskRetryPublisher(
    private val rabbitTemplate: RabbitTemplate,
    private val properties: WorkerProperties,
) {
    fun publish(message: Message, retryCount: Int) {
        val retryMessage = copyMessage(message).apply {
            messageProperties.setHeader(RETRY_COUNT_HEADER, retryCount)
        }
        try {
            rabbitTemplate.send(
                properties.rabbitmq.taskRetryExchange,
                properties.rabbitmq.taskRetryRoutingKey,
                retryMessage,
            )
            log.info(LOG_PUBLISHED_RETRY, properties.rabbitmq.taskRetryQueue, retryCount)
        } catch (exception: AmqpException) {
            throw IllegalStateException(TASK_RETRY_PUBLISH_FAILED_TEMPLATE.format(exception.message), exception)
        }
    }

    private fun copyMessage(message: Message): Message {
        val copiedProperties = MessageProperties().apply {
            contentType = message.messageProperties.contentType
            contentEncoding = message.messageProperties.contentEncoding
            deliveryMode = MessageDeliveryMode.PERSISTENT
            headers.putAll(message.messageProperties.headers)
        }
        return Message(message.body, copiedProperties)
    }

    private companion object {
        private val log = LoggerFactory.getLogger(WorkerTaskRetryPublisher::class.java)
    }
}
