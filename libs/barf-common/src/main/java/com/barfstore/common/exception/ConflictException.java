package com.barfstore.common.exception;

public class ConflictException extends ApplicationException {

  public ConflictException(String messageTemplate, Object... args) {
    super(ErrorCode.CONFLICT, messageTemplate, args);
  }

  public ConflictException(Throwable cause, String messageTemplate, Object... args) {
    super(ErrorCode.CONFLICT, cause, messageTemplate, args);
  }
}
