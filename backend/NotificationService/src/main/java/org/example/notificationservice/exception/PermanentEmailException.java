package org.example.notificationservice.exception;

public class PermanentEmailException extends RuntimeException {
  public PermanentEmailException(String message, Throwable cause) {
    super(message, cause);
  }
}
