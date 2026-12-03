package com.niallmccarra.copperfjord.exceptions;

/**
 * Input that breaks a domain rule. The domain says what is wrong; inbound adapters decide how to
 * report it (the web adapter returns 400 Bad Request for every subtype).
 */
public abstract class DomainValidationException extends RuntimeException {

  protected DomainValidationException(String message) {
    super(message);
  }
}
