package org.nextples.crackhash.manager.service

import org.nextples.crackhash.manager.config.ManagerProperties
import org.nextples.crackhash.manager.constant.ManagerMessages.LOG_DISPATCHING_TASK
import org.nextples.crackhash.manager.constant.ManagerMessages.LOG_TASK_ENQUEUED
import org.nextples.crackhash.manager.constant.ManagerMessages.LOG_TASK_ENQUEUE_DEFERRED
import org.nextples.crackhash.manager.constant.ManagerMessages.TASK_ENQUEUE_FAILED_TEMPLATE
import org.nextples.crackhash.manager.messaging.WorkerTaskPublisher
import org.nextples.crackhash.manager.model.RequestContext
import org.nextples.crackhash.manager.model.RequestTask
import org.nextples.crackhash.manager.model.WorkerTaskRequest
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service

@Service
class WorkerDispatchService(
    private val workerTaskPublisher: WorkerTaskPublisher,
    private val resultAggregator: ResultAggregator,
    private val properties: ManagerProperties,
) {
    fun dispatch(context: RequestContext, tasks: List<RequestTask>) {
        for (task in tasks) {
            submit(context, task)
        }
    }

    private fun submit(context: RequestContext, task: RequestTask) {
        val request = WorkerTaskRequest.from(
            context = context,
            task = task,
            alphabet = properties.alphabet
        )
        try {
            log.info(LOG_DISPATCHING_TASK, task.taskId, context.requestId)
            workerTaskPublisher.publish(request)
            resultAggregator.recordTaskQueued(context.requestId, task.taskId)
            log.info(LOG_TASK_ENQUEUED, task.taskId, context.requestId)
        } catch (exception: Exception) {
            val message = TASK_ENQUEUE_FAILED_TEMPLATE.format(task.taskId, exception.message)
            log.warn(LOG_TASK_ENQUEUE_DEFERRED, task.taskId, context.requestId, message)
        }
    }

    private companion object {
        private val log = LoggerFactory.getLogger(WorkerDispatchService::class.java)
    }
}
