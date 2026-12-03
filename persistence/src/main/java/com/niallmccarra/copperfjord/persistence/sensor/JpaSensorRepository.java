package com.niallmccarra.copperfjord.persistence.sensor;

import com.niallmccarra.copperfjord.exceptions.DuplicateSensorNameException;
import com.niallmccarra.copperfjord.model.sensor.Coordinates;
import com.niallmccarra.copperfjord.model.sensor.NewSensor;
import com.niallmccarra.copperfjord.model.sensor.Sensor;
import com.niallmccarra.copperfjord.model.sensor.SensorId;
import com.niallmccarra.copperfjord.persistence.entity.SensorEntity;
import com.niallmccarra.copperfjord.repository.SensorRepository;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

/** Implements {@link SensorRepository} with JPA, mapping between entities and domain objects. */
@Component
class JpaSensorRepository implements SensorRepository {

  private static final String UNIQUE_VIOLATION = "23505";

  private final SpringDataSensorRepository repository;

  JpaSensorRepository(SpringDataSensorRepository repository) {
    this.repository = repository;
  }

  /**
   * Relies on the database's unique constraint rather than checking first, so two concurrent
   * registrations of the same name can't both succeed.
   */
  @Override
  public Sensor add(NewSensor sensor) {
    var entity =
        new SensorEntity(
            sensor.name(), sensor.location().latitude(), sensor.location().longitude());
    try {
      return toDomain(repository.saveAndFlush(entity));
    } catch (DataIntegrityViolationException e) {
      if (isUniqueViolation(e)) {
        throw new DuplicateSensorNameException(sensor.name());
      }
      throw e;
    }
  }

  /** Postgres reports a unique-constraint violation as SQLSTATE 23505. */
  private static boolean isUniqueViolation(DataIntegrityViolationException e) {
    return NestedExceptionUtils.getMostSpecificCause(e) instanceof SQLException sql
        && UNIQUE_VIOLATION.equals(sql.getSQLState());
  }

  @Override
  public Optional<Sensor> findById(SensorId id) {
    return repository.findById(id.value()).map(JpaSensorRepository::toDomain);
  }

  @Override
  public boolean existsById(SensorId id) {
    return repository.existsById(id.value());
  }

  @Override
  public List<Sensor> findAll() {
    return repository.findAll(Sort.by("id")).stream().map(JpaSensorRepository::toDomain).toList();
  }

  private static Sensor toDomain(SensorEntity entity) {
    return new Sensor(
        new SensorId(entity.getId()),
        entity.getName(),
        new Coordinates(entity.getLatitude(), entity.getLongitude()),
        entity.getCreatedAt());
  }
}
