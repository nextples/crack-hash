package org.nextples.crackhash.worker.controller

import jakarta.servlet.http.HttpServletRequest
import jakarta.validation.ConstraintViolationException
import org.nextples.crackhash.worker.constant.WorkerConstants.FIELD_ERROR_DELIMITER
import org.nextples.crackhash.worker.constant.WorkerConstants.FIELD_ERROR_TEMPLATE
import org.nextples.crackhash.worker.constant.WorkerMessages.MALFORMED_JSON_REQUEST
import org.nextples.crackhash.worker.model.ApiErrorResponse
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.validation.FieldError
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

@RestControllerAdvice
class GlobalExceptionHandler {
    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleValidation(
        exception: MethodArgumentNotValidException,
        request: HttpServletRequest,
    ): ResponseEntity<ApiErrorResponse> {
        val message = exception.bindingResult.fieldErrors
            .joinToString(FIELD_ERROR_DELIMITER, transform = ::formatFieldError)
        return build(HttpStatus.BAD_REQUEST, message, request)
    }

    @ExceptionHandler(ConstraintViolationException::class, IllegalArgumentException::class)
    fun handleBadRequest(exception: Exception, request: HttpServletRequest): ResponseEntity<ApiErrorResponse> =
        build(HttpStatus.BAD_REQUEST, exception.message, request)

    @ExceptionHandler(HttpMessageNotReadableException::class)
    fun handleMalformedBody(
        exception: HttpMessageNotReadableException,
        request: HttpServletRequest,
    ): ResponseEntity<ApiErrorResponse> = build(HttpStatus.BAD_REQUEST, MALFORMED_JSON_REQUEST, request)

    @ExceptionHandler(Exception::class)
    fun handleGeneric(exception: Exception, request: HttpServletRequest): ResponseEntity<ApiErrorResponse> =
        build(HttpStatus.INTERNAL_SERVER_ERROR, exception.message, request)

    private fun build(status: HttpStatus, message: String?, request: HttpServletRequest): ResponseEntity<ApiErrorResponse> =
        ResponseEntity.status(status)
            .body(ApiErrorResponse(status.value(), status.reasonPhrase, message, request.requestURI))

    private fun formatFieldError(fieldError: FieldError): String =
        FIELD_ERROR_TEMPLATE.format(fieldError.field, fieldError.defaultMessage)
}
