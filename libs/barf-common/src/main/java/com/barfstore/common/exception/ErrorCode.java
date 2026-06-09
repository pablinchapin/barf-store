package com.barfstore.common.exception;

import org.springframework.http.HttpStatus;

public enum ErrorCode {
  NOT_FOUND("NOT_FOUND", HttpStatus.NOT_FOUND),
  CONFLICT("CONFLICT", HttpStatus.CONFLICT),
  INSUFFICIENT_STOCK("INSUFFICIENT_STOCK", HttpStatus.UNPROCESSABLE_ENTITY),
  VALIDATION_ERROR("VALIDATION_ERROR", HttpStatus.BAD_REQUEST),
  INTERNAL_ERROR("INTERNAL_ERROR", HttpStatus.INTERNAL_SERVER_ERROR),
  UNAUTHORIZED("UNAUTHORIZED", HttpStatus.UNAUTHORIZED),
  BAD_REQUEST("BAD_REQUEST", HttpStatus.BAD_REQUEST);

  private final String code;
  private final HttpStatus httpStatus;

  ErrorCode(String code, HttpStatus httpStatus) {
    this.code = code;
    this.httpStatus = httpStatus;
  }

  public String getCode() {
    return code;
  }

  public HttpStatus getHttpStatus() {
    return httpStatus;
  }
}
