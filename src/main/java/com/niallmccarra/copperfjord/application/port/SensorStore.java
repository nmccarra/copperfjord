package com.niallmccarra.copperfjord.application.port;

import com.niallmccarra.copperfjord.domain.DuplicateSensorNameException;
import com.niallmccarra.copperfjord.domain.NewSensor;
import com.niallmccarra.copperfjord.domain.Sensor;
import com.niallmccarra.copperfjord.domain.SensorId;
import java.util.List;
import java.util.Optional;

/** Stores and finds sensors. Implemented by an outbound adapter. */
public interface SensorStore {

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
