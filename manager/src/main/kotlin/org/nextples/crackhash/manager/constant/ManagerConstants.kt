package org.nextples.crackhash.manager.constant

object ManagerConstants {
    const val CONFIG_PREFIX = "crackhash"
    const val EXECUTOR_THREAD_PREFIX = "crackhash-manager-"
    const val API_HASH_BASE_PATH = "/api/hash"
    const val CRACK_PATH = "/crack"
    const val STATUS_PATH = "/status"
    const val WORKER_TASK_BASE_PATH = "/internal/api/worker/hash/crack"
    const val WORKER_TASK_PATH = "$WORKER_TASK_BASE_PATH/task"
    const val MANAGER_CALLBACK_BASE_PATH = "/internal/api/manager/hash/crack"
    const val RESULT_PATH = "/result"
    const val MANAGER_CALLBACK_RESULT_PATH = "$MANAGER_CALLBACK_BASE_PATH$RESULT_PATH"
    const val FIELD_ERROR_DELIMITER = "; "
    const val FIELD_ERROR_TEMPLATE = "%s: %s"
    const val HASH_REGEX = "^[a-fA-F0-9]{32}$"
}
