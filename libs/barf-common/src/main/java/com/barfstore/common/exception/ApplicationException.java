package com.barfstore.common.exception;

import com.barfstore.common.formatter.MessageFormatter;

public abstract class ApplicationException extends RuntimeException {

  private final ErrorCode errorCode;

  protected ApplicationException(ErrorCode errorCode, String messageTemplate, Object... args) {
    super(MessageFormatter.format(messageTemplate, args));

    this.errorCode = errorCode;
  }

  protected ApplicationException(
      ErrorCode errorCode, Throwable cause, String messageTemplate, Object... args) {
    super(MessageFormatter.format(messageTemplate, args), cause);

    this.errorCode = errorCode;
  }

  public ErrorCode getErrorCode() {
    return errorCode;
  }
}
