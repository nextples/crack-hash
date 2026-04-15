package org.nextples.crackhash.manager.service

import org.nextples.crackhash.manager.model.RequestContext
import org.nextples.crackhash.manager.model.RequestStatus
import org.nextples.crackhash.manager.repository.RequestDocument
import org.nextples.crackhash.manager.repository.RequestDocumentRepository
import org.springframework.stereotype.Component
import java.util.UUID

@Component
class RequestStore(
    private val repository: RequestDocumentRepository
) {
    fun save(context: RequestContext) = repository.save(RequestDocument.from(context))

    fun find(requestId: UUID): RequestContext? = repository
        .findById(requestId)
        .map(RequestDocument::toContext)
        .orElse(null)

    fun findByStatus(status: RequestStatus): List<RequestContext> = repository
        .findByStatus(status)
        .map(RequestDocument::toContext)
}
