package org.nextples.crackhash.manager.service

import org.nextples.crackhash.manager.exception.RequestNotFoundException
import org.nextples.crackhash.manager.model.DlqTaskInfo
import org.nextples.crackhash.manager.model.HashStatusResponse
import org.nextples.crackhash.manager.model.RequestContext
import org.nextples.crackhash.manager.model.RequestDispatchInfo
import org.nextples.crackhash.manager.model.RequestStatus
import org.nextples.crackhash.manager.model.RequestTask
import org.nextples.crackhash.manager.model.RequestTaskEntry
import org.nextples.crackhash.manager.model.RequestTaskStatus
import org.nextples.crackhash.manager.repository.entity.RequestDocument
import org.nextples.crackhash.manager.repository.RequestDocumentRepository
import org.nextples.crackhash.manager.repository.entity.RequestTaskDocument
import org.nextples.crackhash.manager.repository.RequestTaskDocumentRepository
import org.springframework.data.mongodb.core.MongoTemplate
import org.springframework.data.mongodb.core.query.Criteria
import org.springframework.data.mongodb.core.query.Query
import org.springframework.data.mongodb.core.query.Update
import org.springframework.stereotype.Component
import java.util.UUID

@Component
class RequestStore(
    private val requestRepository: RequestDocumentRepository,
    private val requestTaskRepository: RequestTaskDocumentRepository,
    private val mongoTemplate: MongoTemplate,
) {
    fun createRequest(context: RequestContext) {
        requestRepository.save(RequestDocument.from(context))
    }

    fun initializeTasks(requestId: UUID, tasks: Collection<RequestTask>) {
        val summary = requireRequest(requestId)
        requestRepository.save(
            summary.copy(
                foundWords = emptySet(),
                status = if (tasks.isEmpty()) RequestStatus.READY else RequestStatus.IN_PROGRESS,
                totalTasks = tasks.size,
                completedTasks = 0,
                failedTasks = 0,
                progress = if (tasks.isEmpty()) 100 else 0,
                lastError = null,
            )
        )
        requestTaskRepository.deleteByRequestId(requestId)
        if (tasks.isNotEmpty()) {
            requestTaskRepository.saveAll(tasks.map { RequestTaskDocument.from(requestId, it) })
        }
    }

    fun markTaskQueued(requestId: UUID, taskId: UUID): Boolean =
        transitionTask(
            requestId = requestId,
            taskId = taskId,
            allowedStatuses = listOf(RequestTaskStatus.CREATED),
            update = Update().set(RequestTaskDocument::status.name, RequestTaskStatus.QUEUED),
        )

    fun recordTaskSuccess(requestId: UUID, taskId: UUID, matches: Collection<String>): Boolean {
        if (!transitionTaskToTerminal(requestId, taskId, RequestTaskStatus.SUCCESS, null, null)) {
            return false
        }

        val update = Update().inc(RequestDocument::completedTasks.name, 1)
        if (matches.isNotEmpty()) {
            update.addToSet(RequestDocument::foundWords.name).each(*matches.toTypedArray())
        }
        mongoTemplate.updateFirst(requestQuery(requestId), update, RequestDocument::class.java)
        recalculateSummary(requestId)
        return true
    }

    fun recordTaskFailure(requestId: UUID, taskId: UUID, errorMessage: String?): Boolean {
        if (!transitionTaskToTerminal(requestId, taskId, RequestTaskStatus.ERROR, errorMessage, 1)) {
            return false
        }

        mongoTemplate.updateFirst(
            requestQuery(requestId),
            Update()
                .inc(RequestDocument::failedTasks.name, 1)
                .set(RequestDocument::lastError.name, errorMessage),
            RequestDocument::class.java,
        )
        recalculateSummary(requestId)
        return true
    }

    fun recordTaskDlq(requestId: UUID, taskId: UUID, errorMessage: String?, attempts: Int): Boolean {
        if (!transitionTaskToTerminal(requestId, taskId, RequestTaskStatus.DLQ, errorMessage, maxOf(attempts, 1))) {
            return false
        }

        mongoTemplate.updateFirst(
            requestQuery(requestId),
            Update()
                .inc(RequestDocument::failedTasks.name, 1)
                .set(RequestDocument::lastError.name, errorMessage),
            RequestDocument::class.java,
        )
        recalculateSummary(requestId)
        return true
    }

    fun markFatalError(requestId: UUID, errorMessage: String?) {
        val result = mongoTemplate.updateFirst(
            requestQuery(requestId),
            Update()
                .set(RequestDocument::status.name, RequestStatus.ERROR)
                .set(RequestDocument::lastError.name, errorMessage),
            RequestDocument::class.java,
        )
        if (result.matchedCount == 0L) {
            throw RequestNotFoundException(requestId)
        }
    }

    fun toStatusResponse(requestId: UUID): HashStatusResponse {
        val summary = requireRequest(requestId)
        val matches = summary.foundWords.toList()
        val data = when (summary.status) {
            RequestStatus.IN_PROGRESS -> matches.ifEmpty { null }
            RequestStatus.READY,
            RequestStatus.ERROR -> matches
        }
        return HashStatusResponse(
            status = summary.status,
            progress = summary.progress,
            data = data,
            dlqTasks = requestTaskRepository
                .findByRequestIdAndStatus(requestId, RequestTaskStatus.DLQ)
                .map(RequestTaskDocument::toTask)
                .map(DlqTaskInfo::from),
        )
    }

    fun getSummary(requestId: UUID): RequestDocument = requireRequest(requestId)

    fun findCreatedTasks(): List<RequestTaskEntry> = requestTaskRepository
        .findByStatus(RequestTaskStatus.CREATED)
        .map { RequestTaskEntry(it.requestId, it.toTask()) }

    fun findDispatchInfo(requestId: UUID): RequestDispatchInfo? = requestRepository
        .findById(requestId)
        .map(RequestDocument::toDispatchInfo)
        .orElse(null)

    private fun transitionTaskToTerminal(
        requestId: UUID,
        taskId: UUID,
        nextStatus: RequestTaskStatus,
        errorMessage: String?,
        attemptCount: Int?,
    ): Boolean {
        val update = Update()
            .set(RequestTaskDocument::status.name, nextStatus)
            .set(RequestTaskDocument::lastError.name, errorMessage)
        if (attemptCount != null) {
            update.set(RequestTaskDocument::attemptCount.name, attemptCount)
        }
        return transitionTask(
            requestId = requestId,
            taskId = taskId,
            allowedStatuses = listOf(RequestTaskStatus.CREATED, RequestTaskStatus.QUEUED),
            update = update,
        )
    }

    private fun transitionTask(
        requestId: UUID,
        taskId: UUID,
        allowedStatuses: Collection<RequestTaskStatus>,
        update: Update,
    ): Boolean {
        val result = mongoTemplate.updateFirst(
            Query.query(
                Criteria.where(RequestTaskDocument::taskId.name).`is`(taskId)
                    .and(RequestTaskDocument::requestId.name).`is`(requestId)
                    .and(RequestTaskDocument::status.name).`in`(allowedStatuses),
            ),
            update,
            RequestTaskDocument::class.java,
        )
        return result.modifiedCount > 0
    }

    private fun recalculateSummary(requestId: UUID) {
        repeat(MAX_RECALCULATION_RETRIES) {
            val summary = requireRequest(requestId)
            val recalculated = summary.recalculateState()
            if (recalculated.status == summary.status && recalculated.progress == summary.progress) {
                return
            }

            val result = mongoTemplate.updateFirst(
                Query.query(
                    Criteria.where(RequestDocument::requestId.name).`is`(requestId)
                        .and(RequestDocument::completedTasks.name).`is`(summary.completedTasks)
                        .and(RequestDocument::failedTasks.name).`is`(summary.failedTasks)
                        .and(RequestDocument::totalTasks.name).`is`(summary.totalTasks),
                ),
                Update()
                    .set(RequestDocument::status.name, recalculated.status)
                    .set(RequestDocument::progress.name, recalculated.progress),
                RequestDocument::class.java,
            )
            if (result.matchedCount > 0L) {
                return
            }
        }
    }

    private fun requireRequest(requestId: UUID): RequestDocument =
        requestRepository.findById(requestId).orElseThrow { RequestNotFoundException(requestId) }

    private fun requestQuery(requestId: UUID): Query =
        Query.query(Criteria.where(RequestDocument::requestId.name).`is`(requestId))

    private companion object {
        private const val MAX_RECALCULATION_RETRIES = 8
    }
}
