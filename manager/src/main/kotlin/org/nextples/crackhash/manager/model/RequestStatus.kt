package org.nextples.crackhash.manager.model

enum class RequestStatus {
    IN_PROGRESS, READY, ERROR;

    fun isTerminal(): Boolean = this == READY || this == ERROR
}
