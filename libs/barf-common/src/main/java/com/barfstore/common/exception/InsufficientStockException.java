package com.barfstore.common.exception;

public class InsufficientStockException extends ApplicationException {

  public InsufficientStockException(String messageTemplate, Object... args) {
    super(ErrorCode.CONFLICT, messageTemplate, args);
  }

  public InsufficientStockException(Throwable cause, String messageTemplate, Object... args) {
    super(ErrorCode.INSUFFICIENT_STOCK, cause, messageTemplate, args);
  }
}
