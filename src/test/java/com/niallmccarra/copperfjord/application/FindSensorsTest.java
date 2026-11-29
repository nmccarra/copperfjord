package com.niallmccarra.copperfjord.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.niallmccarra.copperfjord.domain.Coordinates;
import com.niallmccarra.copperfjord.domain.NewSensor;
import com.niallmccarra.copperfjord.domain.SensorId;
import com.niallmccarra.copperfjord.domain.SensorNotFoundException;
import org.junit.jupiter.api.Test;

class FindSensorsTest {

  private final InMemorySensorStore store = new InMemorySensorStore();
  private final FindSensors findSensors = new FindSensors(store);

  @Test
  void allReturnsEverySensorInIdOrder() {
    var eyreSquare = store.add(new NewSensor("Eyre Square", new Coordinates(53.274, -9.049)));
    var salthill = store.add(new NewSensor("Salthill Promenade", new Coordinates(53.259, -9.078)));

    assertThat(findSensors.all()).containsExactly(eyreSquare, salthill);
  }

  @Test
  void allIsEmptyWhenNoSensorsAreRegistered() {
    assertThat(findSensors.all()).isEmpty();
  }

  @Test
  void byIdReturnsTheSensor() {
    var eyreSquare = store.add(new NewSensor("Eyre Square", new Coordinates(53.274, -9.049)));

    assertThat(findSensors.byId(eyreSquare.id())).isEqualTo(eyreSquare);
  }

  @Test
  void byIdThrowsForAnUnknownSensor() {
    assertThatExceptionOfType(SensorNotFoundException.class)
        .isThrownBy(() -> findSensors.byId(new SensorId(42)))
        .satisfies(e -> assertThat(e.sensorId()).isEqualTo(new SensorId(42)));
  }
}
