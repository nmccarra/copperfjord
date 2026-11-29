package com.niallmccarra.copperfjord.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.niallmccarra.copperfjord.domain.Coordinates;
import com.niallmccarra.copperfjord.domain.DuplicateSensorNameException;
import com.niallmccarra.copperfjord.domain.NewSensor;
import org.junit.jupiter.api.Test;

class RegisterSensorTest {

  private static final Coordinates EYRE_SQUARE = new Coordinates(53.274, -9.049);

  private final InMemorySensorStore store = new InMemorySensorStore();
  private final RegisterSensor registerSensor = new RegisterSensor(store);

  @Test
  void registersTheSensorAndReturnsItWithAnId() {
    var sensor = registerSensor.register(new NewSensor("Eyre Square", EYRE_SQUARE));

    assertThat(sensor.id().value()).isPositive();
    assertThat(sensor.name()).isEqualTo("Eyre Square");
    assertThat(sensor.location()).isEqualTo(EYRE_SQUARE);
    assertThat(store.findById(sensor.id())).contains(sensor);
  }

  @Test
  void rejectsADuplicateName() {
    registerSensor.register(new NewSensor("Eyre Square", EYRE_SQUARE));

    assertThatExceptionOfType(DuplicateSensorNameException.class)
        .isThrownBy(() -> registerSensor.register(new NewSensor("Eyre Square", EYRE_SQUARE)))
        .withMessage("A sensor named 'Eyre Square' already exists");
  }
}
