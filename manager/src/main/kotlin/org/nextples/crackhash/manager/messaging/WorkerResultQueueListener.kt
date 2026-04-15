package org.nextples.crackhash.manager.messaging

import com.fasterxml.jackson.databind.ObjectMapper
import org.nextples.crackhash.manager.model.WorkerTaskResultCallbackRequest
import org.nextples.crackhash.manager.service.WorkerResultService
import org.slf4j.LoggerFactory
import org.springframework.amqp.rabbit.annotation.RabbitListener
import org.springframework.stereotype.Component

@Component
class WorkerResultQueueListener(
    private val objectMapper: ObjectMapper,
    private val workerResultService: WorkerResultService,
) {
    @RabbitListener(queues = ["\${crackhash.rabbitmq.result-queue}"])
    fun acceptResult(message: String) {
        val request = objectMapper.readValue(message, WorkerTaskResultCallbackRequest::class.java)
        log.info("Received worker result from RabbitMQ for request {} task {}", request.requestId, request.taskId)
        workerResultService.acceptResult(request)
    }

    private companion object {
        private val log = LoggerFactory.getLogger(WorkerResultQueueListener::class.java)
    }
}
