package org.nextples.crackhash.manager.service

import org.nextples.crackhash.manager.client.WorkerHttpClient
import org.nextples.crackhash.manager.config.ManagerProperties
import org.nextples.crackhash.manager.constant.ManagerConstants.MANAGER_CALLBACK_RESULT_PATH
import org.nextples.crackhash.manager.constant.ManagerMessages.LOG_DISPATCHING_TASK
import org.nextples.crackhash.manager.constant.ManagerMessages.LOG_TASK_ACCEPTED_BY_WORKER
import org.nextples.crackhash.manager.constant.ManagerMessages.LOG_TASK_FAILED_ON_WORKER
import org.nextples.crackhash.manager.constant.ManagerMessages.TASK_EMPTY_RESPONSE_TEMPLATE
import org.nextples.crackhash.manager.constant.ManagerMessages.TASK_FAILED_TEMPLATE
import org.nextples.crackhash.manager.constant.ManagerMessages.TASK_NON_SUCCESS_STATUS_TEMPLATE
import org.nextples.crackhash.manager.model.RequestContext
import org.nextples.crackhash.manager.model.TaskAssignment
import org.nextples.crackhash.manager.model.WorkerTaskRequest
import org.nextples.crackhash.manager.model.WorkerTaskSubmissionResponse
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executor

@Service
class WorkerDispatchService(
    private val workerHttpClient: WorkerHttpClient,
    private val resultAggregator: ResultAggregator,
    private val properties: ManagerProperties,
    private val crackHashExecutor: Executor
) {
    fun dispatch(context: RequestContext, assignments: List<TaskAssignment>) {
        for (assignment in assignments) {
            CompletableFuture
                .supplyAsync({ submit(context, assignment) }, crackHashExecutor)
                .whenComplete { response: WorkerTaskSubmissionResponse?, error: Throwable? ->
                    if (error != null) {
                        val cause = error.cause ?: error
                        val message = TASK_FAILED_TEMPLATE.format(assignment.taskId, cause.message)
                        log.error(message, error)
                        resultAggregator.recordFailure(context.requestId, assignment.taskId, message)
                        return@whenComplete
                    }

                    if (response == null) {
                        val message = TASK_EMPTY_RESPONSE_TEMPLATE.format(assignment.taskId)
                        log.error(message)
                        resultAggregator.recordFailure(context.requestId, assignment.taskId, message)
                        return@whenComplete
                    }

                    if (!response.isAccepted()) {
                        val message = response.errorMessage
                            ?: TASK_NON_SUCCESS_STATUS_TEMPLATE.format(assignment.taskId, response.status)
                        log.error(LOG_TASK_FAILED_ON_WORKER, assignment.taskId, assignment.workerUrl, message)
                        resultAggregator.recordFailure(context.requestId, assignment.taskId, message)
                        return@whenComplete
                    }

                    log.info(LOG_TASK_ACCEPTED_BY_WORKER, assignment.taskId, assignment.workerUrl)
                }
        }
    }

    private fun submit(context: RequestContext, assignment: TaskAssignment): WorkerTaskSubmissionResponse? {
        val request = WorkerTaskRequest.from(
            context = context,
            assignment = assignment,
            alphabet = properties.alphabet,
            callbackUrl = properties.managerCallbackUrl + MANAGER_CALLBACK_RESULT_PATH,
        )
        log.info(LOG_DISPATCHING_TASK, assignment.taskId, context.requestId, assignment.workerUrl)
        return workerHttpClient.submitTask(assignment.workerUrl, request)
    }

    private companion object {
        private val log = LoggerFactory.getLogger(WorkerDispatchService::class.java)
    }
}
