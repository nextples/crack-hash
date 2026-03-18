package org.nextples.crackhash.manager.service

import org.nextples.crackhash.manager.constant.ManagerMessages.LOG_TASK_RANGE_ASSIGNED
import org.nextples.crackhash.manager.model.TaskAssignment
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import java.math.BigInteger
import java.util.UUID

@Component
class TaskPlanner {
    fun planTasks(requestId: UUID, alphabet: String, maxLength: Int, workerUrls: List<String>): List<TaskAssignment> {
        if (workerUrls.isEmpty()) {
            return emptyList()
        }

        val total = calculateTotalCombinations(alphabet.length, maxLength)
        val divRem = total.divideAndRemainder(BigInteger.valueOf(workerUrls.size.toLong()))
        val base = divRem[0]
        val remainder = divRem[1].toInt() // остаток

        val assignments = mutableListOf<TaskAssignment>()
        var start = BigInteger.ZERO
        for (index in workerUrls.indices) {
            val size = base + if (index < remainder) ONE else BigInteger.ZERO
            val end = start + size
            if (size.signum() > 0) {
                assignments += TaskAssignment(UUID.randomUUID(), workerUrls[index], start, end)
                log.info(LOG_TASK_RANGE_ASSIGNED, requestId, workerUrls[index], start, end)
            }
            start = end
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
        private val ONE = BigInteger.ONE
    }
}
