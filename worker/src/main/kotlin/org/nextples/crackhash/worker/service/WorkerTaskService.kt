package org.nextples.crackhash.worker.service

import org.nextples.crackhash.worker.config.WorkerProperties
import org.nextples.crackhash.worker.constant.WorkerMessages.ALPHABET_BLANK
import org.nextples.crackhash.worker.constant.WorkerMessages.END_INDEX_OUTSIDE_SEARCH_SPACE
import org.nextples.crackhash.worker.constant.WorkerMessages.INVALID_RANGE
import org.nextples.crackhash.worker.constant.WorkerMessages.LOG_CALLBACK_DELIVERY_FAILED
import org.nextples.crackhash.worker.constant.WorkerMessages.LOG_TASK_COMPLETED
import org.nextples.crackhash.worker.constant.WorkerMessages.LOG_TASK_FAILED
import org.nextples.crackhash.worker.constant.WorkerMessages.LOG_TASK_FOUND_MATCH
import org.nextples.crackhash.worker.constant.WorkerMessages.LOG_TASK_PROGRESS
import org.nextples.crackhash.worker.constant.WorkerMessages.STOP_WORD_FAILURE_TEMPLATE
import org.nextples.crackhash.worker.constant.WorkerConstants.STOP_WORD
import org.nextples.crackhash.worker.generator.CombinationGenerator
import org.nextples.crackhash.worker.messaging.WorkerResultPublisher
import org.nextples.crackhash.worker.model.WorkerTaskRequest
import org.nextples.crackhash.worker.model.WorkerTaskResponse
import org.nextples.crackhash.worker.model.WorkerTaskStatus
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.math.BigInteger

@Service
class WorkerTaskService(
    private val combinationGenerator: CombinationGenerator,
    private val md5HashService: Md5HashService,
    private val workerResultPublisher: WorkerResultPublisher,
    private val properties: WorkerProperties,
) {
    fun processQueuedTask(request: WorkerTaskRequest) {
        val response = try {
            processTask(request)
        } catch (exception: IllegalArgumentException) {
            log.error(LOG_TASK_FAILED, request.taskId, request.requestId, exception)
            WorkerTaskResponse(request.requestId, request.taskId, WorkerTaskStatus.ERROR, emptyList(), exception.message)
        } catch (exception: Exception) {
            log.error(LOG_TASK_FAILED, request.taskId, request.requestId, exception)
            throw exception
        }
        try {
            workerResultPublisher.publish(response)
        } catch (exception: Exception) {
            log.error(LOG_CALLBACK_DELIVERY_FAILED, request.taskId, request.requestId, exception)
            throw exception
        }
    }

    fun processTask(request: WorkerTaskRequest): WorkerTaskResponse {
        val alphabet = request.alphabet.ifBlank { properties.alphabet }
        val startIndex = BigInteger(request.startIndex)
        val endIndex = BigInteger(request.endIndex)

        validateRange(alphabet, request.maxLength, startIndex, endIndex)
        val matches = findMatches(request, alphabet, startIndex, endIndex)
        return WorkerTaskResponse(request.requestId, request.taskId, WorkerTaskStatus.SUCCESS, matches, null)
    }

    private fun findMatches(
        request: WorkerTaskRequest,
        alphabet: String,
        startIndex: BigInteger,
        endIndex: BigInteger
    ): List<String> {
        val totalCandidates = endIndex.subtract(startIndex)
        val progressLogTracker = ProgressLogTracker(totalCandidates)
        val alphabetChars = alphabet.toCharArray()
        val cursor = combinationGenerator.createCursor(startIndex, alphabetChars.size, request.maxLength)
        val matches = mutableListOf<String>()
        var processedCandidates = BigInteger.ZERO

        var index = startIndex
        while (index < endIndex && cursor.hasCurrent()) {
            val candidate = cursor.currentWord(alphabetChars)
            if (candidate == STOP_WORD) {
                throw IllegalStateException(STOP_WORD_FAILURE_TEMPLATE.format(STOP_WORD))
            }

            if (md5HashService.matches(candidate, request.hash)) {
                matches += candidate
                log.info(LOG_TASK_FOUND_MATCH, request.taskId, candidate, request.requestId)
            }
            cursor.advance()
            processedCandidates = processedCandidates.add(BigInteger.ONE)
            progressLogTracker.logIfReached(request.taskId, request.requestId, processedCandidates)
            index = index.add(BigInteger.ONE)
        }

        log.info(LOG_TASK_COMPLETED, request.taskId, request.requestId, startIndex, endIndex, matches.size)
        return matches
    }

    private fun validateRange(
        alphabet: String,
        maxLength: Int,
        startIndex: BigInteger,
        endIndex: BigInteger
    ) {
        if (alphabet.isBlank()) throw IllegalArgumentException(ALPHABET_BLANK)
        if (startIndex > endIndex) throw IllegalArgumentException(INVALID_RANGE)

        val totalCombinations = combinationGenerator.calculateTotalCombinations(alphabet.length, maxLength)
        if (endIndex > totalCombinations) throw IllegalArgumentException(END_INDEX_OUTSIDE_SEARCH_SPACE)
    }

    private class ProgressLogTracker(
        private val totalCandidates: BigInteger,
    ) {
        private var nextPercent: BigInteger = STEP

        fun logIfReached(taskId: String, requestId: String, processedCandidates: BigInteger) {
            if (totalCandidates.signum() <= 0) {
                return
            }

            while (
                nextPercent < HUNDRED &&
                processedCandidates.multiply(HUNDRED) >= totalCandidates.multiply(nextPercent)
            ) {
                log.info(LOG_TASK_PROGRESS, taskId, requestId, nextPercent)
                nextPercent = nextPercent.add(STEP)
            }
        }

        private companion object {
            private val HUNDRED = BigInteger.valueOf(100)
            private val STEP = BigInteger.valueOf(5)
        }
    }

    private companion object {
        private val log = LoggerFactory.getLogger(WorkerTaskService::class.java)
    }
}
