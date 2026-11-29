package com.niallmccarra.copperfjord.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import com.niallmccarra.copperfjord.TestcontainersConfiguration;
import com.niallmccarra.copperfjord.application.port.SensorStore;
import com.niallmccarra.copperfjord.domain.Coordinates;
import com.niallmccarra.copperfjord.domain.DuplicateSensorNameException;
import com.niallmccarra.copperfjord.domain.NewSensor;
import com.niallmccarra.copperfjord.domain.SensorId;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

/** Tests the {@link SensorStore} port against a real Postgres. Each test's data is rolled back. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class JpaSensorStoreTest {

  private static final Coordinates EYRE_SQUARE = new Coordinates(53.274, -9.049);
  private static final Coordinates SALTHILL = new Coordinates(53.259, -9.078);

  @Autowired private SensorStore store;

  @Test
  void addAssignsAnIdAndCreationTime() {
    var sensor = store.add(new NewSensor("Eyre Square", EYRE_SQUARE));

    assertThat(sensor.id().value()).isPositive();
    assertThat(sensor.name()).isEqualTo("Eyre Square");
    assertThat(sensor.location()).isEqualTo(EYRE_SQUARE);
    assertThat(sensor.createdAt()).isCloseTo(Instant.now(), within(1, ChronoUnit.MINUTES));
  }

  @Test
  void findByIdReturnsTheStoredSensor() {
    var added = store.add(new NewSensor("Eyre Square", EYRE_SQUARE));

    assertThat(store.findById(added.id())).contains(added);
  }

  @Test
  void findByIdIsEmptyForAnUnknownSensor() {
    assertThat(store.findById(new SensorId(999_999))).isEmpty();
  }

  @Test
  void existsByIdReportsWhetherTheSensorIsStored() {
    var added = store.add(new NewSensor("Eyre Square", EYRE_SQUARE));

    assertThat(store.existsById(added.id())).isTrue();
    assertThat(store.existsById(new SensorId(999_999))).isFalse();
  }

  @Test
  void findAllReturnsSensorsInIdOrder() {
    var first = store.add(new NewSensor("Eyre Square", EYRE_SQUARE));
    var second = store.add(new NewSensor("Salthill Promenade", SALTHILL));

    assertThat(store.findAll()).containsExactly(first, second);
  }

  @Test
  void rejectsADuplicateName() {
    store.add(new NewSensor("Eyre Square", EYRE_SQUARE));

    assertThatThrownBy(() -> store.add(new NewSensor("Eyre Square", SALTHILL)))
        .isInstanceOf(DuplicateSensorNameException.class)
        .hasMessage("A sensor named 'Eyre Square' already exists");
  }
}
