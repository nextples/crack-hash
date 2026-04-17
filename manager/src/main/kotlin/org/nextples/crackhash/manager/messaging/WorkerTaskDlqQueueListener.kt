package org.nextples.crackhash.manager.messaging

import com.fasterxml.jackson.databind.ObjectMapper
import org.nextples.crackhash.manager.constant.ManagerConstants.DLQ_ATTEMPTS_HEADER
import org.nextples.crackhash.manager.constant.ManagerConstants.DLQ_ERROR_MESSAGE_HEADER
import org.nextples.crackhash.manager.model.WorkerTaskRequest
import org.nextples.crackhash.manager.service.WorkerTaskDlqService
import org.slf4j.LoggerFactory
import org.springframework.amqp.core.Message
import org.springframework.amqp.rabbit.annotation.RabbitListener
import org.springframework.stereotype.Component

@Component
class WorkerTaskDlqQueueListener(
    private val objectMapper: ObjectMapper,
    private val workerTaskDlqService: WorkerTaskDlqService,
) {
    @RabbitListener(queues = ["\${crackhash.rabbitmq.task-dlq-queue}"])
    fun acceptDeadLetteredTask(payload: String, message: Message) {
        try {
            val request = objectMapper.readValue(payload, WorkerTaskRequest::class.java)
            val attempts = headerAsInt(message, DLQ_ATTEMPTS_HEADER) ?: 0
            val errorMessage = message.messageProperties.headers[DLQ_ERROR_MESSAGE_HEADER]?.toString()
            workerTaskDlqService.acceptDeadLetteredTask(request, attempts, errorMessage)
        } catch (exception: Exception) {
            log.error("Failed to process DLQ task message", exception)
        }
    }

    private fun headerAsInt(message: Message, headerName: String): Int? =
        when (val value = message.messageProperties.headers[headerName]) {
            is Int -> value
            is Long -> value.toInt()
            is Number -> value.toInt()
            is String -> value.toIntOrNull()
            null -> null
            else -> value.toString().toIntOrNull()
        }

    private companion object {
        private val log = LoggerFactory.getLogger(WorkerTaskDlqQueueListener::class.java)
    }
}
