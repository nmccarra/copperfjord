package com.niallmccarra.copperfjord.application;

import com.niallmccarra.copperfjord.application.port.SensorStore;
import com.niallmccarra.copperfjord.domain.DuplicateSensorNameException;
import com.niallmccarra.copperfjord.domain.NewSensor;
import com.niallmccarra.copperfjord.domain.Sensor;

/** Registers a new sensor so it can report readings. */
public class RegisterSensor {

  private final SensorStore sensors;

  public RegisterSensor(SensorStore sensors) {
    this.sensors = sensors;
  }

  /**
   * Registers the sensor and returns it with its assigned ID.
   *
   * @throws DuplicateSensorNameException if a sensor with the same name already exists
   */
  public Sensor register(NewSensor sensor) {
    return sensors.add(sensor);
  }
}
