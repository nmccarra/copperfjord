package com.niallmccarra.copperfjord.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.niallmccarra.copperfjord.exceptions.DuplicateSensorNameException;
import com.niallmccarra.copperfjord.model.sensor.Coordinates;
import com.niallmccarra.copperfjord.model.sensor.NewSensor;
import org.junit.jupiter.api.Test;

class SensorRegistrationServiceTest {

  private static final Coordinates EYRE_SQUARE = new Coordinates(53.274, -9.049);

  private final InMemorySensorRepository store = new InMemorySensorRepository();
  private final SensorRegistrationService sensorRegistrationService =
      new SensorRegistrationService(store);

  @Test
  void registersTheSensorAndReturnsItWithAnId() {
    var sensor = sensorRegistrationService.register(new NewSensor("Eyre Square", EYRE_SQUARE));

    assertThat(sensor.id().value()).isPositive();
    assertThat(sensor.name()).isEqualTo("Eyre Square");
    assertThat(sensor.location()).isEqualTo(EYRE_SQUARE);
    assertThat(store.findById(sensor.id())).contains(sensor);
  }

  @Test
  void rejectsADuplicateName() {
    sensorRegistrationService.register(new NewSensor("Eyre Square", EYRE_SQUARE));

    assertThatExceptionOfType(DuplicateSensorNameException.class)
        .isThrownBy(
            () -> sensorRegistrationService.register(new NewSensor("Eyre Square", EYRE_SQUARE)))
        .withMessage("A sensor named 'Eyre Square' already exists");
  }
}
