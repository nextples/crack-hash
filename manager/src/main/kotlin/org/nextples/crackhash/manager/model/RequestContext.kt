package org.nextples.crackhash.manager.model

import java.util.UUID
import java.util.concurrent.ConcurrentSkipListSet

class RequestContext(
    val requestId: UUID,
    val hash: String,
    val maxLength: Int,
) {
    private val foundWords = ConcurrentSkipListSet<String>()
    private val assignedTaskIds = hashSetOf<UUID>()
    private val finishedTaskIds = hashSetOf<UUID>()

    @get:Synchronized
    var status: RequestStatus = RequestStatus.IN_PROGRESS
        private set

    @get:Synchronized
    var totalTasks: Int = 0
        private set

    @get:Synchronized
    var completedTasks: Int = 0
        private set

    @get:Synchronized
    var failedTasks: Int = 0
        private set

    @get:Synchronized
    var progress: Int = 0
        private set

    @get:Synchronized
    var lastError: String? = null
        private set

    @Synchronized
    fun initializeTasks(taskIds: Collection<UUID>) {
        totalTasks = taskIds.size
        completedTasks = 0
        failedTasks = 0
        progress = if (taskIds.isEmpty()) 100 else 0
        assignedTaskIds.clear()
        assignedTaskIds.addAll(taskIds)
        finishedTaskIds.clear()
        if (taskIds.isEmpty()) {
            status = RequestStatus.READY
        }
    }

    @Synchronized
    fun markTaskSuccess(taskId: UUID, matches: Collection<String>): Boolean {
        if (!startCompletion(taskId)) {
            return false
        }
        foundWords.addAll(matches)
        completedTasks++
        refreshStatus()
        return true
    }

    @Synchronized
    fun markTaskFailure(taskId: UUID, errorMessage: String?): Boolean {
        if (!startCompletion(taskId)) {
            return false
        }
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
    fun snapshotMatches(): List<String> = foundWords.toList()

    private fun startCompletion(taskId: UUID): Boolean {
        if (taskId !in assignedTaskIds || taskId in finishedTaskIds) {
            return false
        }
        finishedTaskIds += taskId
        return true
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
