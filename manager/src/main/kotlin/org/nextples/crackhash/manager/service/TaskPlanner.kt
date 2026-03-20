package org.nextples.crackhash.manager.service

import org.nextples.crackhash.manager.config.ManagerProperties
import org.nextples.crackhash.manager.constant.ManagerMessages.LOG_TASK_RANGE_ASSIGNED
import org.nextples.crackhash.manager.model.TaskAssignment
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import java.math.BigInteger
import java.util.UUID

@Component
class TaskPlanner(
    private val properties: ManagerProperties
) {
    fun planTasks(requestId: UUID, alphabet: String, maxLength: Int, workerUrls: List<String>): List<TaskAssignment> {
        if (workerUrls.isEmpty()) {
            return emptyList()
        }

        val total = calculateTotalCombinations(alphabet.length, maxLength)
        if (total.signum() == 0) {
            return emptyList()
        }

        val assignments = mutableListOf<TaskAssignment>()
        val chunkSize = BigInteger.valueOf(properties.worker.taskChunkSize)
        var start = BigInteger.ZERO
        var workerIndex = 0

        while (start < total) {
            val end = minOf(start + chunkSize, total)
            val workerUrl = workerUrls[workerIndex % workerUrls.size]
            assignments += TaskAssignment(UUID.randomUUID(), workerUrl, start, end)
            log.info(LOG_TASK_RANGE_ASSIGNED, requestId, workerUrl, start, end)
            start = end
            workerIndex++
        }

        return assignments
    }

    // alphabetSize^1 + ... + alphabetSize^maxLength
    private fun calculateTotalCombinations(alphabetSize: Int, maxLength: Int): BigInteger {
        var total = BigInteger.ZERO
        var power = BigInteger.ONE
        val base = BigInteger.valueOf(alphabetSize.toLong())
        for (length in 1..maxLength) {
            power = power.multiply(base)
            total = total.add(power)
        }
        return total
    }

    private companion object {
        private val log = LoggerFactory.getLogger(TaskPlanner::class.java)
    }
}
