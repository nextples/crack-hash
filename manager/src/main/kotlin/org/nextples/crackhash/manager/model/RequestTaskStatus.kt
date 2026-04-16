package org.nextples.crackhash.manager.model

enum class RequestTaskStatus {
    CREATED,
    QUEUED,
    SUCCESS,
    ERROR;

    fun isTerminal(): Boolean = this == SUCCESS || this == ERROR
}
