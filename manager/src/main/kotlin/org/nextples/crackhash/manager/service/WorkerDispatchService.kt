package org.nextples.crackhash.manager.service

import org.nextples.crackhash.manager.config.ManagerProperties
import org.nextples.crackhash.manager.constant.ManagerMessages.LOG_DISPATCHING_TASK
import org.nextples.crackhash.manager.constant.ManagerMessages.LOG_TASK_ENQUEUED
import org.nextples.crackhash.manager.constant.ManagerMessages.TASK_ENQUEUE_FAILED_TEMPLATE
import org.nextples.crackhash.manager.constant.ManagerMessages.TASK_FAILED_TEMPLATE
import org.nextples.crackhash.manager.messaging.WorkerTaskPublisher
import org.nextples.crackhash.manager.model.RequestContext
import org.nextples.crackhash.manager.model.TaskAssignment
import org.nextples.crackhash.manager.model.WorkerTaskRequest
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service

@Service
class WorkerDispatchService(
    private val workerTaskPublisher: WorkerTaskPublisher,
    private val resultAggregator: ResultAggregator,
    private val properties: ManagerProperties,
) {
    fun dispatch(context: RequestContext, assignments: List<TaskAssignment>) {
        for (assignment in assignments) {
            submit(context, assignment)
        }
    }

    private fun submit(context: RequestContext, assignment: TaskAssignment) {
        val request = WorkerTaskRequest.from(
            context = context,
            assignment = assignment,
            alphabet = properties.alphabet
        )
        try {
            log.info(LOG_DISPATCHING_TASK, assignment.taskId, context.requestId)
            workerTaskPublisher.publish(request)
            log.info(LOG_TASK_ENQUEUED, assignment.taskId, context.requestId)
        } catch (exception: Exception) {
            val message = TASK_ENQUEUE_FAILED_TEMPLATE.format(assignment.taskId, exception.message)
            log.error(TASK_FAILED_TEMPLATE.format(assignment.taskId, exception.message), exception)
            resultAggregator.recordFailure(context.requestId, assignment.taskId, message)
        }
    }

    private companion object {
        private val log = LoggerFactory.getLogger(WorkerDispatchService::class.java)
    }
}
