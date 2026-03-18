package org.nextples.crackhash.manager.service

import org.nextples.crackhash.manager.model.RequestContext
import org.springframework.stereotype.Component
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

@Component
class RequestStore {
    private val store = ConcurrentHashMap<UUID, RequestContext>()

    fun save(context: RequestContext) {
        store[context.requestId] = context
    }

    fun find(requestId: UUID): RequestContext? = store[requestId]
}
