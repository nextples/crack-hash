package org.nextples.crackhash.worker.model

data class ApiErrorResponse(
    val status: Int,
    val error: String,
    val message: String?,
    val path: String
)
