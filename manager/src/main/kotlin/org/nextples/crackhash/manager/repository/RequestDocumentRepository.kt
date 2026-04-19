package org.nextples.crackhash.manager.repository

import org.nextples.crackhash.manager.model.RequestStatus
import org.nextples.crackhash.manager.repository.entity.RequestDocument
import org.springframework.data.repository.CrudRepository
import java.util.UUID

interface RequestDocumentRepository : CrudRepository<RequestDocument, UUID> {
    fun findByStatus(status: RequestStatus): List<RequestDocument>
}
