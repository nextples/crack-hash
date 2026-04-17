package org.nextples.crackhash.worker.constant

object WorkerConstants {
    const val CONFIG_PREFIX = "crackhash"
    const val EXECUTOR_THREAD_PREFIX = "crackhash-worker-"
    const val HASH_REGEX = "^[a-fA-F0-9]{32}$"
    const val NON_NEGATIVE_INTEGER_REGEX = "^\\d+$"
    const val MD5_ALGORITHM = "MD5"
    const val RETRY_COUNT_HEADER = "retry_count"
    const val DLQ_ATTEMPTS_HEADER = "x-crackhash-attempts"
    const val DLQ_ERROR_MESSAGE_HEADER = "x-crackhash-error-message"
    const val STOP_WORD = "bom"
}
