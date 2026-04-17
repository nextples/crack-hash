package org.nextples.crackhash.manager.model

import java.util.UUID
import java.util.concurrent.ConcurrentSkipListSet

class RequestContext(
    val requestId: UUID,
    val hash: String,
    val maxLength: Int,
    private val foundWords: ConcurrentSkipListSet<String> = ConcurrentSkipListSet(),
    private val tasks: MutableMap<UUID, RequestTask> = linkedMapOf(),
    initialStatus: RequestStatus = RequestStatus.IN_PROGRESS,
    initialTotalTasks: Int = 0,
    initialCompletedTasks: Int = 0,
    initialFailedTasks: Int = 0,
    initialProgress: Int = 0,
    initialLastError: String? = null
) {
    @get:Synchronized
    var status: RequestStatus = initialStatus
        private set

    @get:Synchronized
    var totalTasks: Int = initialTotalTasks
        private set

    @get:Synchronized
    var completedTasks: Int = initialCompletedTasks
        private set

    @get:Synchronized
    var failedTasks: Int = initialFailedTasks
        private set

    @get:Synchronized
    var progress: Int = initialProgress
        private set

    @get:Synchronized
    var lastError: String? = initialLastError
        private set

    @Synchronized
    fun initializeTasks(tasks: Collection<RequestTask>) {
        totalTasks = tasks.size
        completedTasks = 0
        failedTasks = 0
        progress = if (tasks.isEmpty()) 100 else 0
        this.tasks.clear()
        tasks.associateByTo(this.tasks, RequestTask::taskId)
        lastError = null
        status = if (tasks.isEmpty()) RequestStatus.READY else RequestStatus.IN_PROGRESS
    }

    @Synchronized
    fun markTaskQueued(taskId: UUID): Boolean {
        val task = tasks[taskId] ?: return false
        if (task.status != RequestTaskStatus.CREATED) {
            return false
        }
        tasks[taskId] = task.markQueued()
        return true
    }

    @Synchronized
    fun markTaskSuccess(taskId: UUID, matches: Collection<String>): Boolean {
        val task = startCompletion(taskId) ?: return false
        tasks[taskId] = task.markSuccess()
        foundWords.addAll(matches)
        completedTasks++
        refreshStatus()
        return true
    }

    @Synchronized
    fun markTaskFailure(taskId: UUID, errorMessage: String?): Boolean {
        val task = startCompletion(taskId) ?: return false
        tasks[taskId] = task.markFailure(errorMessage)
        failedTasks++
        lastError = errorMessage
        status = RequestStatus.ERROR
        refreshStatus()
        return true
    }

    @Synchronized
    fun markTaskDlq(taskId: UUID, errorMessage: String?, attempts: Int): Boolean {
        val task = startCompletion(taskId) ?: return false
        tasks[taskId] = task.markDeadLettered(errorMessage, attempts)
        failedTasks++
        lastError = errorMessage
        status = RequestStatus.ERROR
        refreshStatus()
        return true
    }

    @Synchronized
    fun markFatalError(errorMessage: String?) {
        lastError = errorMessage
        status = RequestStatus.ERROR
    }

    @Synchronized
    fun getSnapshotMatches(): List<String> = foundWords.toList()

    @Synchronized
    fun getSnapshotTasks(): List<RequestTask> = tasks.values.toList()

    @Synchronized
    fun getSnapshotCreatedTasks(): List<RequestTask> =
        tasks.values.filter { it.status == RequestTaskStatus.CREATED }

    @Synchronized
    fun getSnapshotDlqTasks(): List<RequestTask> =
        tasks.values.filter { it.status == RequestTaskStatus.DLQ }

    private fun startCompletion(taskId: UUID): RequestTask? {
        val task = tasks[taskId] ?: return null
        if (task.status.isTerminal()) {
            return null
        }
        return task
    }

    private fun refreshStatus() {
        if (totalTasks <= 0) {
            progress = 100
            status = if (failedTasks > 0) RequestStatus.ERROR else RequestStatus.READY
            return
        }

        progress = ((completedTasks + failedTasks) * 100) / totalTasks
        status = when {
            completedTasks + failedTasks == totalTasks -> {
                progress = 100
                if (failedTasks > 0) RequestStatus.ERROR else RequestStatus.READY
            }

            failedTasks > 0 -> RequestStatus.ERROR
            else -> RequestStatus.IN_PROGRESS
        }
    }
}
