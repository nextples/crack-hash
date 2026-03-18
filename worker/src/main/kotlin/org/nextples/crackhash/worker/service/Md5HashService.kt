package org.nextples.crackhash.worker.service

import org.nextples.crackhash.worker.constant.WorkerConstants.MD5_ALGORITHM
import org.nextples.crackhash.worker.constant.WorkerMessages.MD5_ALGORITHM_UNAVAILABLE
import org.springframework.stereotype.Service
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.NoSuchAlgorithmException
import java.util.*

@Service
class Md5HashService {
    fun matches(candidate: String, expectedHash: String): Boolean =
        md5(candidate) == expectedHash.lowercase()

    fun md5(value: String): String =
        try {
            val digest = MessageDigest.getInstance(MD5_ALGORITHM)
            val hash = digest.digest(value.toByteArray(StandardCharsets.UTF_8))
            HexFormat.of().formatHex(hash)
        } catch (exception: NoSuchAlgorithmException) {
            throw IllegalStateException(MD5_ALGORITHM_UNAVAILABLE, exception)
        }
}
