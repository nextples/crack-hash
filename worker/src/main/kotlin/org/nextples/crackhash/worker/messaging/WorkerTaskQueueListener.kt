package org.nextples.crackhash.worker.messaging

import com.fasterxml.jackson.core.JsonProcessingException
import com.fasterxml.jackson.databind.ObjectMapper
import com.rabbitmq.client.Channel
import org.nextples.crackhash.worker.constant.WorkerMessages.LOG_RECEIVED_QUEUED_TASK
import org.nextples.crackhash.worker.constant.WorkerMessages.LOG_DLQ_PUBLICATION_FAILED
import org.nextples.crackhash.worker.constant.WorkerMessages.LOG_RETRY_PUBLICATION_FAILED
import org.nextples.crackhash.worker.constant.WorkerMessages.LOG_TASK_MOVED_TO_DLQ
import org.nextples.crackhash.worker.constant.WorkerMessages.LOG_TASK_SCHEDULED_FOR_RETRY
import org.nextples.crackhash.worker.constant.WorkerMessages.TASK_MESSAGE_PARSE_FAILED
import org.nextples.crackhash.worker.constant.WorkerConstants.RETRY_COUNT_HEADER
import org.nextples.crackhash.worker.config.WorkerProperties
import org.nextples.crackhash.worker.model.WorkerTaskRequest
import org.nextples.crackhash.worker.service.WorkerTaskService
import org.slf4j.LoggerFactory
import org.springframework.amqp.core.Message
import org.springframework.amqp.rabbit.annotation.RabbitListener
import org.springframework.stereotype.Component

@Component
class WorkerTaskQueueListener(
    private val objectMapper: ObjectMapper,
    private val workerTaskService: WorkerTaskService,
    private val workerTaskRetryPublisher: WorkerTaskRetryPublisher,
    private val workerTaskDlqPublisher: WorkerTaskDlqPublisher,
    private val properties: WorkerProperties,
) {
    @RabbitListener(
        queues = ["\${crackhash.rabbitmq.task-queue}"],
        containerFactory = "workerTaskListenerContainerFactory",
    )
    fun handleTask(payload: String, message: Message, channel: Channel) {
        val deliveryTag = message.messageProperties.deliveryTag
        val attempt = resolveAttempt(message)
        try {
            val request = objectMapper.readValue(payload, WorkerTaskRequest::class.java)
            log.info(LOG_RECEIVED_QUEUED_TASK, request.taskId, request.requestId)
            workerTaskService.processQueuedTask(request)
            channel.basicAck(deliveryTag, false)
        } catch (exception: JsonProcessingException) {
            log.error(TASK_MESSAGE_PARSE_FAILED, exception)
            moveToDlq(message, deliveryTag, attempt, exception.message, channel)
        } catch (exception: Exception) {
            if (attempt <= properties.rabbitmq.taskMaxAttempts) {
                log.warn(LOG_TASK_SCHEDULED_FOR_RETRY, deliveryTag, attempt, properties.rabbitmq.taskRetryDelayMs, exception)
                scheduleRetry(message, deliveryTag, attempt, channel)
            } else {
                log.error(LOG_TASK_MOVED_TO_DLQ, deliveryTag, attempt, exception)
                moveToDlq(message, deliveryTag, attempt, exception.message, channel)
            }
        }
    }

    private fun scheduleRetry(message: Message, deliveryTag: Long, attempt: Int, channel: Channel) {
        try {
            workerTaskRetryPublisher.publish(message, attempt)
            channel.basicAck(deliveryTag, false)
        } catch (exception: Exception) {
            log.error(LOG_RETRY_PUBLICATION_FAILED, deliveryTag, exception)
            channel.basicNack(deliveryTag, false, true)
        }
    }

    private fun moveToDlq(
        message: Message,
        deliveryTag: Long,
        attempt: Int,
        errorMessage: String?,
        channel: Channel,
    ) {
        try {
            workerTaskDlqPublisher.publish(message, errorMessage, attempt)
            channel.basicAck(deliveryTag, false)
        } catch (exception: Exception) {
            log.error(LOG_DLQ_PUBLICATION_FAILED, deliveryTag, exception)
            channel.basicNack(deliveryTag, false, true)
        }
    }

    private fun resolveAttempt(message: Message): Int =
        when (val value = message.messageProperties.headers[RETRY_COUNT_HEADER]) {
            is Number -> value.toInt() + 1
            is String -> (value.toIntOrNull() ?: 0) + 1
            null -> 1
            else -> (value.toString().toIntOrNull() ?: 0) + 1
        }

    private companion object {
        private val log = LoggerFactory.getLogger(WorkerTaskQueueListener::class.java)
    }
}
