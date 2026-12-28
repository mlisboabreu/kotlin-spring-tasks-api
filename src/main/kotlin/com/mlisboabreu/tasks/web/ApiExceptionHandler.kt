package com.mlisboabreu.tasks.web

import com.mlisboabreu.tasks.service.EmailAlreadyUsedException
import com.mlisboabreu.tasks.service.InvalidCredentialsException
import com.mlisboabreu.tasks.service.NotFoundException
import org.springframework.http.HttpStatus
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException

data class ErrorResponse(val message: String, val details: List<String> = emptyList())

@RestControllerAdvice
class ApiExceptionHandler {

    @ExceptionHandler(NotFoundException::class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    fun notFound(e: NotFoundException) = ErrorResponse(e.message ?: "Not found")

    @ExceptionHandler(EmailAlreadyUsedException::class)
    @ResponseStatus(HttpStatus.CONFLICT)
    fun conflict(e: EmailAlreadyUsedException) = ErrorResponse(e.message ?: "Conflict")

    @ExceptionHandler(InvalidCredentialsException::class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    fun unauthorized(e: InvalidCredentialsException) = ErrorResponse(e.message ?: "Unauthorized")

    @ExceptionHandler(MethodArgumentNotValidException::class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    fun invalid(e: MethodArgumentNotValidException) = ErrorResponse(
        message = "Validation failed",
        details = e.bindingResult.fieldErrors.map { "${it.field}: ${it.defaultMessage}" },
    )

    @ExceptionHandler(HttpMessageNotReadableException::class, MethodArgumentTypeMismatchException::class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    fun unreadable(e: Exception) = ErrorResponse("Malformed request")
}
