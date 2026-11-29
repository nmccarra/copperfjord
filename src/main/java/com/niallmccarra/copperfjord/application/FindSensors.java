package com.niallmccarra.copperfjord.application;

import com.niallmccarra.copperfjord.application.port.SensorStore;
import com.niallmccarra.copperfjord.domain.Sensor;
import com.niallmccarra.copperfjord.domain.SensorId;
import com.niallmccarra.copperfjord.domain.SensorNotFoundException;
import java.util.List;

/** Looks up registered sensors. */
public class FindSensors {

  private final SensorStore sensors;

  public FindSensors(SensorStore sensors) {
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
