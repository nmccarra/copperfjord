package com.niallmccarra.copperfjord.exceptions;

/** A sensor's ID, name or location breaks a domain rule. */
public class InvalidSensorException extends DomainValidationException {

  public InvalidSensorException(String message) {
    super(message);
  }
}
