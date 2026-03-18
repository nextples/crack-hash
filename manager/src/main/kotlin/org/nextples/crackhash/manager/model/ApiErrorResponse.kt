package org.nextples.crackhash.manager.model

data class ApiErrorResponse(
    val status: Int,
    val error: String,
    val message: String?,
    val path: String
)
