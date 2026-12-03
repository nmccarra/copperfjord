package com.niallmccarra.copperfjord.service;

import com.niallmccarra.copperfjord.exceptions.DuplicateSensorNameException;
import com.niallmccarra.copperfjord.model.sensor.NewSensor;
import com.niallmccarra.copperfjord.model.sensor.Sensor;
import com.niallmccarra.copperfjord.repository.SensorRepository;

/** Registers a new sensor so it can report readings. */
public class SensorRegistrationService {

  private final SensorRepository sensors;

  public SensorRegistrationService(SensorRepository sensors) {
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
