package org.nextples.crackhash.worker.client

import org.nextples.crackhash.worker.constant.WorkerMessages.CALLBACK_SEND_FAILED_TEMPLATE
import org.nextples.crackhash.worker.constant.WorkerMessages.LOG_SENT_CALLBACK
import org.nextples.crackhash.worker.model.WorkerTaskResponse
import org.slf4j.LoggerFactory
import org.springframework.http.HttpEntity
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClientException
import org.springframework.web.client.RestTemplate
import org.springframework.web.client.postForEntity

@Component
class ManagerCallbackClient(
    private val restTemplate: RestTemplate,
) {
    fun sendResult(callbackUrl: String, response: WorkerTaskResponse) {
        val headers = HttpHeaders().apply {
            contentType = MediaType.APPLICATION_JSON
        }

        try {
            restTemplate.postForEntity<Void>(callbackUrl, HttpEntity(response, headers))
            log.info(LOG_SENT_CALLBACK, response.requestId, response.taskId, callbackUrl)
        } catch (exception: RestClientException) {
            throw IllegalStateException(CALLBACK_SEND_FAILED_TEMPLATE.format(exception.message), exception)
        }
    }

    private companion object {
        private val log = LoggerFactory.getLogger(ManagerCallbackClient::class.java)
    }
}
