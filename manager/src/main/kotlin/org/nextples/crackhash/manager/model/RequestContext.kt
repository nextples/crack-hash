package org.nextples.crackhash.manager.model

import java.util.UUID
import java.util.concurrent.ConcurrentSkipListSet

class RequestContext(
    val requestId: UUID,
    val hash: String,
    val maxLength: Int,
    private val foundWords: ConcurrentSkipListSet<String> = ConcurrentSkipListSet(),
    private val assignedTaskIds: MutableSet<UUID> = hashSetOf(),
    private val finishedTaskIds: MutableSet<UUID> = hashSetOf(),
    private val taskAssignments: MutableMap<UUID, TaskAssignment> = linkedMapOf(),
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
    fun initializeTasks(assignments: Collection<TaskAssignment>) {
        totalTasks = assignments.size
        completedTasks = 0
        failedTasks = 0
        progress = if (assignments.isEmpty()) 100 else 0
        assignedTaskIds.clear()
        assignedTaskIds.addAll(assignments.map(TaskAssignment::taskId))
        finishedTaskIds.clear()
        taskAssignments.clear()
        assignments.associateByTo(taskAssignments, TaskAssignment::taskId)
        lastError = null
        status = if (assignments.isEmpty()) RequestStatus.READY else RequestStatus.IN_PROGRESS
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
    fun getSnapshotMatches(): List<String> = foundWords.toList()

    @Synchronized
    fun getSnapshotAssignedTaskIds(): Set<UUID> = assignedTaskIds.toSet()

    @Synchronized
    fun getSnapshotFinishedTaskIds(): Set<UUID> = finishedTaskIds.toSet()

    @Synchronized
    fun getSnapshotTaskAssignments(): List<TaskAssignment> = taskAssignments.values.toList()

    @Synchronized
    fun getSnapshotPendingTaskAssignments(): List<TaskAssignment> =
        taskAssignments.values.filter { assignment -> assignment.taskId !in finishedTaskIds }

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
