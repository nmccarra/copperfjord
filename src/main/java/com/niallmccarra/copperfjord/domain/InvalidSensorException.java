package com.niallmccarra.copperfjord.domain;

/** A sensor's ID, name or location breaks a domain rule. */
public class InvalidSensorException extends DomainValidationException {

  public InvalidSensorException(String message) {
    super(message);
  }
}
