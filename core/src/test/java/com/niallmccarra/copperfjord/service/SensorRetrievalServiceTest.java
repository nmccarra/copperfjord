package com.niallmccarra.copperfjord.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.niallmccarra.copperfjord.exceptions.SensorNotFoundException;
import com.niallmccarra.copperfjord.model.sensor.Coordinates;
import com.niallmccarra.copperfjord.model.sensor.NewSensor;
import com.niallmccarra.copperfjord.model.sensor.SensorId;
import org.junit.jupiter.api.Test;

class SensorRetrievalServiceTest {

  private final InMemorySensorRepository store = new InMemorySensorRepository();
  private final SensorRetrievalService sensorRetrievalService = new SensorRetrievalService(store);

  @Test
  void allReturnsEverySensorInIdOrder() {
    var eyreSquare = store.add(new NewSensor("Eyre Square", new Coordinates(53.274, -9.049)));
    var salthill = store.add(new NewSensor("Salthill Promenade", new Coordinates(53.259, -9.078)));

    assertThat(sensorRetrievalService.all()).containsExactly(eyreSquare, salthill);
  }

  @Test
  void allIsEmptyWhenNoSensorsAreRegistered() {
    assertThat(sensorRetrievalService.all()).isEmpty();
  }

  @Test
  void byIdReturnsTheSensor() {
    var eyreSquare = store.add(new NewSensor("Eyre Square", new Coordinates(53.274, -9.049)));

    assertThat(sensorRetrievalService.byId(eyreSquare.id())).isEqualTo(eyreSquare);
  }

  @Test
  void byIdThrowsForAnUnknownSensor() {
    assertThatExceptionOfType(SensorNotFoundException.class)
        .isThrownBy(() -> sensorRetrievalService.byId(new SensorId(42)))
        .satisfies(e -> assertThat(e.sensorId()).isEqualTo(new SensorId(42)));
  }
}
