package com.niallmccarra.copperfjord.repository;

import com.niallmccarra.copperfjord.exceptions.DuplicateSensorNameException;
import com.niallmccarra.copperfjord.model.sensor.NewSensor;
import com.niallmccarra.copperfjord.model.sensor.Sensor;
import com.niallmccarra.copperfjord.model.sensor.SensorId;
import java.util.List;
import java.util.Optional;

/** Stores and finds sensors. Implemented by an outbound adapter. */
public interface SensorRepository {

  /**
   * Stores a new sensor and returns it with its assigned ID and creation time.
   *
   * @throws DuplicateSensorNameException if a sensor with the same name already exists
   */
  Sensor add(NewSensor sensor);

  Optional<Sensor> findById(SensorId id);

  boolean existsById(SensorId id);

  /** All sensors, ordered by ID. */
  List<Sensor> findAll();
}
