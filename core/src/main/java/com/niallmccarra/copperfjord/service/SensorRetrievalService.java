package com.niallmccarra.copperfjord.service;

import com.niallmccarra.copperfjord.exceptions.SensorNotFoundException;
import com.niallmccarra.copperfjord.model.sensor.Sensor;
import com.niallmccarra.copperfjord.model.sensor.SensorId;
import com.niallmccarra.copperfjord.repository.SensorRepository;
import java.util.List;

/** Looks up registered sensors. */
public class SensorRetrievalService {

  private final SensorRepository sensors;

  public SensorRetrievalService(SensorRepository sensors) {
    this.sensors = sensors;
  }

  /** All sensors, ordered by ID. */
  public List<Sensor> all() {
    return sensors.findAll();
  }

  /**
   * The sensor with the given ID.
   *
   * @throws SensorNotFoundException if no sensor has that ID
   */
  public Sensor byId(SensorId id) {
    return sensors.findById(id).orElseThrow(() -> new SensorNotFoundException(id));
  }
}
