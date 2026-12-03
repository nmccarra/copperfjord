package com.niallmccarra.copperfjord.model.sensor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.niallmccarra.copperfjord.exceptions.InvalidSensorException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CoordinatesTest {

  @Test
  void acceptsAPositionInGalway() {
    var eyreSquare = new Coordinates(53.274, -9.049);

    assertThat(eyreSquare.latitude()).isEqualTo(53.274);
    assertThat(eyreSquare.longitude()).isEqualTo(-9.049);
  }

  @ParameterizedTest
  @CsvSource({"-90, -180", "90, 180", "0, 0"})
  void acceptsTheBoundaries(double latitude, double longitude) {
    new Coordinates(latitude, longitude);
  }

  @ParameterizedTest
  @CsvSource({"-90.1, 0", "90.1, 0", "NaN, 0"})
  void rejectsLatitudeOutOfRange(double latitude, double longitude) {
    assertThatExceptionOfType(InvalidSensorException.class)
        .isThrownBy(() -> new Coordinates(latitude, longitude))
        .withMessageContaining("Latitude");
  }

  @ParameterizedTest
  @CsvSource({"0, -180.1", "0, 180.1", "0, NaN"})
  void rejectsLongitudeOutOfRange(double latitude, double longitude) {
    assertThatExceptionOfType(InvalidSensorException.class)
        .isThrownBy(() -> new Coordinates(latitude, longitude))
        .withMessageContaining("Longitude");
  }
}
