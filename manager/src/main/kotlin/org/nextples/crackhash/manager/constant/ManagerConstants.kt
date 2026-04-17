package org.nextples.crackhash.manager.constant

object ManagerConstants {
    const val CONFIG_PREFIX = "crackhash"
    const val EXECUTOR_THREAD_PREFIX = "crackhash-manager-"
    const val API_HASH_BASE_PATH = "/api/hash"
    const val CRACK_PATH = "/crack"
    const val STATUS_PATH = "/status"
    const val FIELD_ERROR_DELIMITER = "; "
    const val FIELD_ERROR_TEMPLATE = "%s: %s"
    const val HASH_REGEX = "^[a-fA-F0-9]{32}$"
    const val DLQ_ATTEMPTS_HEADER = "x-crackhash-attempts"
    const val DLQ_ERROR_MESSAGE_HEADER = "x-crackhash-error-message"
}
