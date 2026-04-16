package org.nextples.crackhash.worker.messaging

import com.fasterxml.jackson.core.JsonProcessingException
import com.fasterxml.jackson.databind.ObjectMapper
import com.rabbitmq.client.Channel
import org.nextples.crackhash.worker.constant.WorkerMessages.LOG_RECEIVED_QUEUED_TASK
import org.nextples.crackhash.worker.constant.WorkerMessages.LOG_TASK_REQUEUED
import org.nextples.crackhash.worker.constant.WorkerMessages.TASK_MESSAGE_PARSE_FAILED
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
) {
    @RabbitListener(queues = ["\${crackhash.rabbitmq.task-queue}"])
    fun handleTask(payload: String, message: Message, channel: Channel) {
        val deliveryTag = message.messageProperties.deliveryTag
        try {
            val request = objectMapper.readValue(payload, WorkerTaskRequest::class.java)
            log.info(LOG_RECEIVED_QUEUED_TASK, request.taskId, request.requestId)
            workerTaskService.processQueuedTask(request)
            channel.basicAck(deliveryTag, false)
        } catch (exception: JsonProcessingException) {
            log.error(TASK_MESSAGE_PARSE_FAILED, exception)
            channel.basicReject(deliveryTag, false)
        } catch (exception: Exception) {
            log.error(LOG_TASK_REQUEUED, deliveryTag, exception)
            channel.basicNack(deliveryTag, false, true)
        }
    }

    private companion object {
        private val log = LoggerFactory.getLogger(WorkerTaskQueueListener::class.java)
    }
}
