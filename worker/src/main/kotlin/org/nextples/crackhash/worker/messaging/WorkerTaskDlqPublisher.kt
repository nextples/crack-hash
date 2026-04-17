package org.nextples.crackhash.worker.messaging

import org.nextples.crackhash.worker.config.WorkerProperties
import org.nextples.crackhash.worker.constant.WorkerConstants.DLQ_ATTEMPTS_HEADER
import org.nextples.crackhash.worker.constant.WorkerConstants.DLQ_ERROR_MESSAGE_HEADER
import org.nextples.crackhash.worker.constant.WorkerMessages.LOG_PUBLISHED_DLQ
import org.nextples.crackhash.worker.constant.WorkerMessages.TASK_DLQ_PUBLISH_FAILED_TEMPLATE
import org.slf4j.LoggerFactory
import org.springframework.amqp.AmqpException
import org.springframework.amqp.core.Message
import org.springframework.amqp.core.MessageDeliveryMode
import org.springframework.amqp.core.MessageProperties
import org.springframework.amqp.rabbit.core.RabbitTemplate
import org.springframework.stereotype.Component

@Component
class WorkerTaskDlqPublisher(
    private val rabbitTemplate: RabbitTemplate,
    private val properties: WorkerProperties,
) {
    fun publish(message: Message, errorMessage: String?, attempts: Int) {
        val dlqMessage = copyMessage(message).apply {
            messageProperties.setHeader(DLQ_ATTEMPTS_HEADER, attempts)
            messageProperties.setHeader(DLQ_ERROR_MESSAGE_HEADER, errorMessage ?: "Unknown worker failure")
        }
        try {
            rabbitTemplate.send(
                properties.rabbitmq.taskDlqExchange,
                properties.rabbitmq.taskDlqRoutingKey,
                dlqMessage,
            )
            log.info(LOG_PUBLISHED_DLQ, properties.rabbitmq.taskDlqQueue, attempts)
        } catch (exception: AmqpException) {
            throw IllegalStateException(TASK_DLQ_PUBLISH_FAILED_TEMPLATE.format(exception.message), exception)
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
        private val log = LoggerFactory.getLogger(WorkerTaskDlqPublisher::class.java)
    }
}
