package org.nextples.crackhash.manager.controller

import jakarta.validation.Valid
import org.nextples.crackhash.manager.constant.ManagerConstants.API_HASH_BASE_PATH
import org.nextples.crackhash.manager.constant.ManagerConstants.CRACK_PATH
import org.nextples.crackhash.manager.constant.ManagerConstants.STATUS_PATH
import org.nextples.crackhash.manager.constant.ManagerMessages.LOG_RECEIVED_CRACK_REQUEST
import org.nextples.crackhash.manager.model.HashCrackRequest
import org.nextples.crackhash.manager.model.HashCrackResponse
import org.nextples.crackhash.manager.model.HashStatusResponse
import org.nextples.crackhash.manager.service.RequestService
import org.slf4j.LoggerFactory
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping(API_HASH_BASE_PATH)
@Validated
class HashCrackController(
    private val requestService: RequestService
) {
    @PostMapping(CRACK_PATH)
    fun crack(@Valid @RequestBody request: HashCrackRequest): HashCrackResponse {
        log.info(LOG_RECEIVED_CRACK_REQUEST, request.hash, request.maxLength)
        return HashCrackResponse(requestService.create(request).toString())
    }

    @GetMapping(STATUS_PATH)
    fun status(@RequestParam requestId: UUID): HashStatusResponse = requestService.getStatus(requestId)

    private companion object {
        private val log = LoggerFactory.getLogger(HashCrackController::class.java)
    }
}
