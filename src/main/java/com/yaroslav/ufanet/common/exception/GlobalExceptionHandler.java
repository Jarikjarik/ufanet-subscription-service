package com.yaroslav.ufanet.common.exception;

import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.stream.Collectors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

  @ExceptionHandler(BadRequestException.class)
  @ResponseStatus(HttpStatus.BAD_REQUEST)
  public ErrorResponse handleBadRequest(BadRequestException exception, HttpServletRequest request) {
    return buildError(HttpStatus.BAD_REQUEST, exception.getMessage(), request);
  }

  @ExceptionHandler(NotFoundException.class)
  @ResponseStatus(HttpStatus.NOT_FOUND)
  public ErrorResponse handleNotFound(NotFoundException exception, HttpServletRequest request) {
    return buildError(HttpStatus.NOT_FOUND, exception.getMessage(), request);
  }

  @ExceptionHandler(ConflictException.class)
  @ResponseStatus(HttpStatus.CONFLICT)
  public ErrorResponse handleConflict(ConflictException exception, HttpServletRequest request) {
    return buildError(HttpStatus.CONFLICT, exception.getMessage(), request);
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  @ResponseStatus(HttpStatus.BAD_REQUEST)
  public ErrorResponse handleValidation(
      MethodArgumentNotValidException exception,
      HttpServletRequest request
  ) {
    String message = exception.getBindingResult().getFieldErrors().stream()
        .map(error -> error.getField() + ": " + error.getDefaultMessage())
        .collect(Collectors.joining("; "));

    return buildError(HttpStatus.BAD_REQUEST, message, request);
  }

  @ExceptionHandler(HttpMessageNotReadableException.class)
  @ResponseStatus(HttpStatus.BAD_REQUEST)
  public ErrorResponse handleNotReadable(
      HttpMessageNotReadableException exception,
      HttpServletRequest request
  ) {
    String message = "Invalid request body";

    if (exception.getCause() instanceof InvalidFormatException invalidFormatException) {
      message = "Invalid value: " + invalidFormatException.getValue();
    }

    return buildError(HttpStatus.BAD_REQUEST, message, request);
  }

  @ExceptionHandler(DataIntegrityViolationException.class)
  @ResponseStatus(HttpStatus.CONFLICT)
  public ErrorResponse handleDataIntegrity(
      DataIntegrityViolationException exception,
      HttpServletRequest request
  ) {
    return buildError(
        HttpStatus.CONFLICT,
        "Request conflicts with existing data",
        request
    );
  }

  @ExceptionHandler(Exception.class)
  @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
  public ErrorResponse handleUnexpected(Exception exception, HttpServletRequest request) {
    return buildError(
        HttpStatus.INTERNAL_SERVER_ERROR,
        "Unexpected server error",
        request
    );
  }

  @ExceptionHandler(CacheUnavailableException.class)
  @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
  public ErrorResponse handleCacheUnavailable(
      CacheUnavailableException exception,
      HttpServletRequest request
  ) {
    return buildError(HttpStatus.SERVICE_UNAVAILABLE, exception.getMessage(), request);
  }

  private ErrorResponse buildError(
      HttpStatus status,
      String message,
      HttpServletRequest request
  ) {
    return new ErrorResponse(
        LocalDateTime.now(),
        status.value(),
        status.getReasonPhrase(),
        message,
        request.getRequestURI()
    );
  }
}