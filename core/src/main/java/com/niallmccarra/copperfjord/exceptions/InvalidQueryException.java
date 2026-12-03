package com.niallmccarra.copperfjord.exceptions;

/** A metrics query is invalid, for example no metrics or an unknown statistic. */
public class InvalidQueryException extends DomainValidationException {

  public InvalidQueryException(String message) {
    super(message);
  }
}
