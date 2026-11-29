package com.niallmccarra.copperfjord.adapter.out.persistence;

import com.niallmccarra.copperfjord.application.port.SensorStore;
import com.niallmccarra.copperfjord.domain.Coordinates;
import com.niallmccarra.copperfjord.domain.NewSensor;
import com.niallmccarra.copperfjord.domain.Sensor;
import com.niallmccarra.copperfjord.domain.SensorId;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

/** Implements {@link SensorStore} with JPA, mapping between entities and domain objects. */
@Component
class JpaSensorStore implements SensorStore {

  private final SensorJpaRepository repository;

  JpaSensorStore(SensorJpaRepository repository) {
    this.repository = repository;
  }

  @Override
  public Sensor add(NewSensor sensor) {
    var entity =
        new SensorEntity(
            sensor.name(), sensor.location().latitude(), sensor.location().longitude());
    return toDomain(repository.saveAndFlush(entity));
  }

  @Override
  public Optional<Sensor> findById(SensorId id) {
    return repository.findById(id.value()).map(JpaSensorStore::toDomain);
  }

  @Override
  public boolean existsById(SensorId id) {
    return repository.existsById(id.value());
  }

  @Override
  public List<Sensor> findAll() {
    return repository.findAll(Sort.by("id")).stream().map(JpaSensorStore::toDomain).toList();
  }

  private static Sensor toDomain(SensorEntity entity) {
    return new Sensor(
        new SensorId(entity.getId()),
        entity.getName(),
        new Coordinates(entity.getLatitude(), entity.getLongitude()),
        entity.getCreatedAt());
  }
}
