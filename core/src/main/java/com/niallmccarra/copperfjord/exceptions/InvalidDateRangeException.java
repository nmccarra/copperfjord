package com.niallmccarra.copperfjord.exceptions;

/** A query's date range breaks a rule. The web layer returns 400 Bad Request. */
public class InvalidDateRangeException extends DomainValidationException {

  public InvalidDateRangeException(String message) {
    super(message);
  }
}
