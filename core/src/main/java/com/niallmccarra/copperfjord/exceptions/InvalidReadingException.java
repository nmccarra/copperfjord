package com.niallmccarra.copperfjord.exceptions;

/** A metric reading breaks a domain rule, for example a value outside its metric's valid range. */
public class InvalidReadingException extends DomainValidationException {

  public InvalidReadingException(String message) {
    super(message);
  }
}
