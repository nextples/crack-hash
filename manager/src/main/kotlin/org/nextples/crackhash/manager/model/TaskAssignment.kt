package org.nextples.crackhash.manager.model

import java.math.BigInteger
import java.util.UUID

data class TaskAssignment(
    val taskId: UUID,
    val startIndex: BigInteger,
    val endIndex: BigInteger
)
