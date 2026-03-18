package org.nextples.crackhash.worker.constant

object WorkerConstants {
    const val CONFIG_PREFIX = "crackhash"
    const val EXECUTOR_THREAD_PREFIX = "crackhash-worker-"
    const val WORKER_TASK_BASE_PATH = "/internal/api/worker/hash/crack"
    const val TASK_PATH = "/task"
    const val FIELD_ERROR_DELIMITER = "; "
    const val FIELD_ERROR_TEMPLATE = "%s: %s"
    const val HASH_REGEX = "^[a-fA-F0-9]{32}$"
    const val NON_NEGATIVE_INTEGER_REGEX = "^\\d+$"
    const val MD5_ALGORITHM = "MD5"
}
