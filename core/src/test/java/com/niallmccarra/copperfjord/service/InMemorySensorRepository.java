package com.niallmccarra.copperfjord.service;

import com.niallmccarra.copperfjord.exceptions.DuplicateSensorNameException;
import com.niallmccarra.copperfjord.model.sensor.NewSensor;
import com.niallmccarra.copperfjord.model.sensor.Sensor;
import com.niallmccarra.copperfjord.model.sensor.SensorId;
import com.niallmccarra.copperfjord.repository.SensorRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** A {@link SensorRepository} in memory, following the port's contract, for use-case unit tests. */
class InMemorySensorRepository implements SensorRepository {

  static final Instant CREATED_AT = Instant.parse("2026-11-28T12:00:00Z");

  private final List<Sensor> sensors = new ArrayList<>();

  @Override
  public Sensor add(NewSensor sensor) {
    if (sensors.stream().anyMatch(existing -> existing.name().equals(sensor.name()))) {
      throw new DuplicateSensorNameException(sensor.name());
    }
    var stored =
        new Sensor(new SensorId(sensors.size() + 1L), sensor.name(), sensor.location(), CREATED_AT);
    sensors.add(stored);
    return stored;
  }

  @Override
  public Optional<Sensor> findById(SensorId id) {
    return sensors.stream().filter(sensor -> sensor.id().equals(id)).findFirst();
  }

  @Override
  public boolean existsById(SensorId id) {
    return findById(id).isPresent();
  }

  @Override
  public List<Sensor> findAll() {
    return List.copyOf(sensors);
  }
}
