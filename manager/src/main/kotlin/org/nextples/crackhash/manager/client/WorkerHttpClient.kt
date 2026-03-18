package org.nextples.crackhash.manager.client

import org.nextples.crackhash.manager.constant.ManagerConstants.WORKER_TASK_PATH
import org.nextples.crackhash.manager.constant.ManagerMessages.WORKER_CALL_FAILED_TEMPLATE
import org.nextples.crackhash.manager.constant.ManagerMessages.WORKER_RETURNED_HTTP_TEMPLATE
import org.nextples.crackhash.manager.constant.ManagerMessages.WORKER_UNAVAILABLE_TEMPLATE
import org.nextples.crackhash.manager.exception.WorkerCommunicationException
import org.nextples.crackhash.manager.model.WorkerTaskRequest
import org.nextples.crackhash.manager.model.WorkerTaskSubmissionResponse
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.reactive.function.client.WebClient
import org.springframework.web.reactive.function.client.WebClientRequestException
import org.springframework.web.reactive.function.client.WebClientResponseException
import org.springframework.web.reactive.function.client.bodyToMono

@Component
class WorkerHttpClient(
    private val webClient: WebClient,
) {
    fun submitTask(workerUrl: String, request: WorkerTaskRequest): WorkerTaskSubmissionResponse? =
        try {
            webClient
                .post()
                .uri(workerUrl + WORKER_TASK_PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .retrieve()
                .bodyToMono<WorkerTaskSubmissionResponse>()
                .block()
        } catch (exception: WebClientResponseException) {
            throw WorkerCommunicationException(
                WORKER_RETURNED_HTTP_TEMPLATE.format(exception.statusCode),
                exception,
            )
        } catch (exception: WebClientRequestException) {
            throw WorkerCommunicationException(
                WORKER_UNAVAILABLE_TEMPLATE.format(exception.message),
                exception,
            )
        } catch (exception: Exception) {
            throw WorkerCommunicationException(
                WORKER_CALL_FAILED_TEMPLATE.format(exception.message),
                exception,
            )
        }
}
