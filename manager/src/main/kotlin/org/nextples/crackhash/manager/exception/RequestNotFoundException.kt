package org.nextples.crackhash.manager.exception

import org.nextples.crackhash.manager.constant.ManagerMessages.REQUEST_NOT_FOUND_TEMPLATE
import java.util.UUID

class RequestNotFoundException(requestId: UUID) : RuntimeException(REQUEST_NOT_FOUND_TEMPLATE.format(requestId))
