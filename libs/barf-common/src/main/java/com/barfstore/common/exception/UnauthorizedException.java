package com.barfstore.common.exception;

public class UnauthorizedException extends ApplicationException {

  public UnauthorizedException(String messageTemplate, Object... args) {
    super(ErrorCode.UNAUTHORIZED, messageTemplate, args);
  }

  public UnauthorizedException(Throwable cause, String messageTemplate, Object... args) {
    super(ErrorCode.UNAUTHORIZED, cause, messageTemplate, args);
  }
}
