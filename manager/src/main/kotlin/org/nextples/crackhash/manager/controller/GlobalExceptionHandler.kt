package org.nextples.crackhash.manager.controller

import jakarta.servlet.http.HttpServletRequest
import jakarta.validation.ConstraintViolationException
import org.nextples.crackhash.manager.constant.ManagerConstants.FIELD_ERROR_DELIMITER
import org.nextples.crackhash.manager.constant.ManagerConstants.FIELD_ERROR_TEMPLATE
import org.nextples.crackhash.manager.constant.ManagerMessages.MALFORMED_JSON_REQUEST
import org.nextples.crackhash.manager.exception.RequestNotFoundException
import org.nextples.crackhash.manager.model.ApiErrorResponse
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.validation.FieldError
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException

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

    @ExceptionHandler(
        ConstraintViolationException::class,
        MethodArgumentTypeMismatchException::class,
        IllegalArgumentException::class,
    )
    fun handleBadRequest(exception: Exception, request: HttpServletRequest): ResponseEntity<ApiErrorResponse> =
        build(HttpStatus.BAD_REQUEST, exception.message, request)

    @ExceptionHandler(HttpMessageNotReadableException::class)
    fun handleMalformedBody(
        exception: HttpMessageNotReadableException,
        request: HttpServletRequest,
    ): ResponseEntity<ApiErrorResponse> = build(HttpStatus.BAD_REQUEST, MALFORMED_JSON_REQUEST, request)

    @ExceptionHandler(RequestNotFoundException::class)
    fun handleNotFound(
        exception: RequestNotFoundException,
        request: HttpServletRequest,
    ): ResponseEntity<ApiErrorResponse> = build(HttpStatus.NOT_FOUND, exception.message, request)

    @ExceptionHandler(Exception::class)
    fun handleGeneric(exception: Exception, request: HttpServletRequest): ResponseEntity<ApiErrorResponse> =
        build(HttpStatus.INTERNAL_SERVER_ERROR, exception.message, request)

    private fun build(status: HttpStatus, message: String?, request: HttpServletRequest): ResponseEntity<ApiErrorResponse> =
        ResponseEntity.status(status)
            .body(ApiErrorResponse(status.value(), status.reasonPhrase, message, request.requestURI))

    private fun formatFieldError(fieldError: FieldError): String =
        FIELD_ERROR_TEMPLATE.format(fieldError.field, fieldError.defaultMessage)
}
