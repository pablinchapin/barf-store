package com.barfstore.common.exception;

public class ResourceNotFoundException extends ApplicationException {

  public ResourceNotFoundException(String messageTemplate, Object... args) {
    super(ErrorCode.NOT_FOUND, messageTemplate, args);
  }

  public ResourceNotFoundException(Throwable cause, String messageTemplate, Object... args) {
    super(ErrorCode.NOT_FOUND, cause, messageTemplate, args);
  }
}
