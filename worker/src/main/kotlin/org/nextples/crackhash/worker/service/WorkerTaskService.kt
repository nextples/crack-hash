package org.nextples.crackhash.worker.service

import org.nextples.crackhash.worker.client.ManagerCallbackClient
import org.nextples.crackhash.worker.config.WorkerProperties
import org.nextples.crackhash.worker.constant.WorkerMessages.ALPHABET_BLANK
import org.nextples.crackhash.worker.constant.WorkerMessages.END_INDEX_OUTSIDE_SEARCH_SPACE
import org.nextples.crackhash.worker.constant.WorkerMessages.INVALID_RANGE
import org.nextples.crackhash.worker.constant.WorkerMessages.LOG_CALLBACK_DELIVERY_FAILED
import org.nextples.crackhash.worker.constant.WorkerMessages.LOG_TASK_ACCEPTED
import org.nextples.crackhash.worker.constant.WorkerMessages.LOG_TASK_COMPLETED
import org.nextples.crackhash.worker.constant.WorkerMessages.LOG_TASK_FAILED
import org.nextples.crackhash.worker.constant.WorkerMessages.LOG_TASK_FOUND_MATCH
import org.nextples.crackhash.worker.constant.WorkerMessages.LOG_TASK_PROGRESS
import org.nextples.crackhash.worker.generator.CombinationGenerator
import org.nextples.crackhash.worker.model.WorkerTaskRequest
import org.nextples.crackhash.worker.model.WorkerTaskResponse
import org.nextples.crackhash.worker.model.WorkerTaskSubmissionResponse
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.math.BigInteger
import java.util.concurrent.Executor

@Service
class WorkerTaskService(
    private val combinationGenerator: CombinationGenerator,
    private val md5HashService: Md5HashService,
    private val managerCallbackClient: ManagerCallbackClient,
    private val properties: WorkerProperties,
    private val workerTaskExecutor: Executor
) {
    fun submit(request: WorkerTaskRequest): WorkerTaskSubmissionResponse {
        val alphabet = request.alphabet.ifBlank { properties.alphabet }
        val startIndex = BigInteger(request.startIndex)
        val endIndex = BigInteger(request.endIndex)
        validateRange(alphabet, request.maxLength, startIndex, endIndex)

        workerTaskExecutor.execute {
            val response = processTask(request, alphabet, startIndex, endIndex)
            sendCallback(request, response)
        }
        log.info(LOG_TASK_ACCEPTED, request.taskId, request.requestId, request.startIndex, request.endIndex,)
        return WorkerTaskSubmissionResponse.accepted(request.requestId, request.taskId)
    }

    private fun processTask(
        request: WorkerTaskRequest,
        alphabet: String,
        startIndex: BigInteger,
        endIndex: BigInteger
    ): WorkerTaskResponse {
        try {
            val totalCandidates = endIndex.subtract(startIndex)
            val progressLogTracker = ProgressLogTracker(totalCandidates)
            val alphabetChars = alphabet.toCharArray()
            val cursor = combinationGenerator.createCursor(startIndex, alphabetChars.size, request.maxLength)
            val matches = mutableListOf<String>()
            var processedCandidates = BigInteger.ZERO

            var index = startIndex
            while (index < endIndex && cursor.hasCurrent()) {
                val candidate = cursor.currentWord(alphabetChars)
                if (md5HashService.matches(candidate, request.hash)) {
                    matches += candidate
                    log.info(LOG_TASK_FOUND_MATCH, request.taskId, candidate, request.requestId)
                }
                cursor.advance()
                processedCandidates = processedCandidates.add(BigInteger.ONE)
                progressLogTracker.logIfReached(request.taskId, request.requestId, processedCandidates)
                index = index.add(BigInteger.ONE)
            }

            log.info(LOG_TASK_COMPLETED, request.taskId, request.requestId, startIndex, endIndex, matches.size,)
            return WorkerTaskResponse.success(request.requestId, request.taskId, matches)
        } catch (exception: Exception) {
            log.error(LOG_TASK_FAILED, request.taskId, request.requestId, exception)
            return WorkerTaskResponse.error(request.requestId, request.taskId, exception.message)
        }
    }

    private fun sendCallback(request: WorkerTaskRequest, response: WorkerTaskResponse) {
        try {
            managerCallbackClient.sendResult(request.callbackUrl, response)
        } catch (exception: Exception) {
            log.error(LOG_CALLBACK_DELIVERY_FAILED, request.taskId, request.requestId, exception)
        }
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
