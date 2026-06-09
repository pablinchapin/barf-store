package com.barfstore.common.exception;

import java.time.Instant;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@AutoConfiguration
@RestControllerAdvice
public class GlobalExceptionHandler {

  private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

  public record ErrorBody(
      String errorCode, int status, String error, String message, Instant timestamp) {}

  @ExceptionHandler(ApplicationException.class)
  public ResponseEntity<ErrorBody> handleApplication(ApplicationException ex) {
    ErrorCode errorCode = ex.getErrorCode(); // now an enum, not a String
    log.warn("Application exception [{}]: {}", errorCode.getCode(), ex.getMessage());
    return build(errorCode.getHttpStatus(), errorCode.getCode(), ex.getMessage());
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ErrorBody> handleValidation(MethodArgumentNotValidException ex) {
    String message =
        ex.getBindingResult().getFieldErrors().stream()
            .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
            .collect(Collectors.joining(", "));
    return build(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_ERROR.getCode(), message);
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<ErrorBody> handleGeneric(Exception ex) {
    log.error("Unhandled exception", ex); // log the full stack trace here only
    return build(
        HttpStatus.INTERNAL_SERVER_ERROR,
        ErrorCode.INTERNAL_ERROR.getCode(),
        "An unexpected error occurred");
  }

  private ResponseEntity<ErrorBody> build(HttpStatus status, String errorCode, String message) {
    return ResponseEntity.status(status)
        .body(
            new ErrorBody(
                errorCode, status.value(), status.getReasonPhrase(), message, Instant.now()));
  }
}
