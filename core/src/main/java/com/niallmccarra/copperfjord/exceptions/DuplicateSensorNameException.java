package com.niallmccarra.copperfjord.exceptions;

/** A sensor with this name already exists. The web adapter returns 409 Conflict. */
public class DuplicateSensorNameException extends RuntimeException {

  private final String name;

  public DuplicateSensorNameException(String name) {
    super("A sensor named '" + name + "' already exists");
    this.name = name;
  }

  public String name() {
    return name;
  }
}
