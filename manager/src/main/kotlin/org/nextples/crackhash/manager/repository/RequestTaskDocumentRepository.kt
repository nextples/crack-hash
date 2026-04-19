package org.nextples.crackhash.manager.repository

import org.nextples.crackhash.manager.model.RequestTaskStatus
import org.nextples.crackhash.manager.repository.entity.RequestTaskDocument
import org.springframework.data.repository.CrudRepository
import java.util.UUID

interface RequestTaskDocumentRepository : CrudRepository<RequestTaskDocument, UUID> {
    fun deleteByRequestId(requestId: UUID): Long

    fun findByRequestIdAndStatus(requestId: UUID, status: RequestTaskStatus): List<RequestTaskDocument>

    fun findByStatus(status: RequestTaskStatus): List<RequestTaskDocument>
}
