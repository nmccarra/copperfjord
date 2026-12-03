package com.niallmccarra.copperfjord.model.sensor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import com.niallmccarra.copperfjord.exceptions.InvalidSensorException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class NewSensorTest {

  private static final Coordinates GALWAY = new Coordinates(53.274, -9.049);

  @Test
  void stripsSurroundingWhitespaceFromTheName() {
    assertThat(new NewSensor("  Eyre Square  ", GALWAY).name()).isEqualTo("Eyre Square");
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "   ", "\t"})
  void rejectsABlankName(String name) {
    assertThatExceptionOfType(InvalidSensorException.class)
        .isThrownBy(() -> new NewSensor(name, GALWAY))
        .withMessageContaining("blank");
  }

  @Test
  void acceptsANameAtTheMaximumLength() {
    var name = "x".repeat(NewSensor.MAX_NAME_LENGTH);

    assertThat(new NewSensor(name, GALWAY).name()).hasSize(NewSensor.MAX_NAME_LENGTH);
  }

  @Test
  void rejectsANameOverTheMaximumLength() {
    var name = "x".repeat(NewSensor.MAX_NAME_LENGTH + 1);

    assertThatExceptionOfType(InvalidSensorException.class)
        .isThrownBy(() -> new NewSensor(name, GALWAY));
  }

  @Test
  void requiresANameAndALocation() {
    assertThatNullPointerException().isThrownBy(() -> new NewSensor(null, GALWAY));
    assertThatNullPointerException().isThrownBy(() -> new NewSensor("Eyre Square", null));
  }
}
