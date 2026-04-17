package org.nextples.crackhash.manager.model

enum class RequestTaskStatus {
    CREATED,
    QUEUED,
    SUCCESS,
    ERROR,
    DLQ;

    fun isTerminal(): Boolean = this == SUCCESS || this == ERROR || this == DLQ
}
