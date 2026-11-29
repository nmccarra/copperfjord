package com.niallmccarra.copperfjord.domain;

/** A metric reading breaks a domain rule, for example a value outside its metric's valid range. */
public class InvalidReadingException extends DomainValidationException {

  public InvalidReadingException(String message) {
    super(message);
  }
}
