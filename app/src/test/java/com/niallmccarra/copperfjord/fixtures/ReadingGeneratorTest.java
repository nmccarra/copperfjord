package com.niallmccarra.copperfjord.fixtures;

import static org.assertj.core.api.Assertions.assertThat;

import com.niallmccarra.copperfjord.model.MetricReading;
import com.niallmccarra.copperfjord.model.MetricType;
import com.niallmccarra.copperfjord.model.SensorId;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

class ReadingGeneratorTest {

  private static final Instant START = Instant.parse("2026-11-01T00:00:00Z");
  private static final Instant END = START.plus(Duration.ofDays(14));
  private static final Duration QUARTER_HOUR = Duration.ofMinutes(15);
  private static final SensorId ID = new SensorId(1);
  private static final GalwaySensor INLAND = GalwaySensor.ALL.getFirst(); // Eyre Square
  private static final GalwaySensor COASTAL = GalwaySensor.ALL.get(1); // Salthill Promenade

  private final ReadingGenerator generator = new ReadingGenerator(42);

  @Test
  void generatesOneReadingPerMetricAtEachInterval() {
    var readings =
        generator.generate(ID, INLAND, START, START.plus(Duration.ofDays(1)), QUARTER_HOUR);

    assertThat(readings).hasSize(96 * 3);
    assertThat(readings).allMatch(reading -> reading.sensorId().equals(ID));
    assertThat(readings.getFirst().recordedAt()).isEqualTo(START);
    assertThat(readings.getLast().recordedAt())
        .isEqualTo(START.plus(Duration.ofHours(24)).minus(QUARTER_HOUR));
  }

  @Test
  void isDeterministicForTheSameSeed() {
    var first = generator.generate(ID, INLAND, START, END, QUARTER_HOUR);
    var second = new ReadingGenerator(42).generate(ID, INLAND, START, END, QUARTER_HOUR);

    assertThat(second).isEqualTo(first);
  }

  @Test
  void differsForADifferentSeed() {
    var first = generator.generate(ID, INLAND, START, END, QUARTER_HOUR);
    var other = new ReadingGenerator(7).generate(ID, INLAND, START, END, QUARTER_HOUR);

    assertThat(other).isNotEqualTo(first);
  }

  @Test
  void keepsValuesInBelievableLateNovemberRanges() {
    var readings = generator.generate(ID, COASTAL, START, END, QUARTER_HOUR);

    assertThat(values(readings, MetricType.TEMPERATURE)).allMatch(t -> t >= 0 && t <= 18);
    assertThat(values(readings, MetricType.HUMIDITY)).allMatch(h -> h >= 60 && h <= 98);
    assertThat(values(readings, MetricType.WIND_SPEED)).allMatch(w -> w >= 0 && w <= 150);
  }

  @Test
  void isWarmestInTheAfternoonAndColdestBeforeDawn() {
    var readings = generator.generate(ID, INLAND, START, END, QUARTER_HOUR);

    var afternoon = average(readings, MetricType.TEMPERATURE, hourBetween(14, 16));
    var beforeDawn = average(readings, MetricType.TEMPERATURE, hourBetween(2, 4));

    assertThat(afternoon - beforeDawn).isGreaterThan(4);
  }

  @Test
  void isMoreHumidWhenColder() {
    var readings = generator.generate(ID, INLAND, START, END, QUARTER_HOUR);

    var afternoon = average(readings, MetricType.HUMIDITY, hourBetween(14, 16));
    var beforeDawn = average(readings, MetricType.HUMIDITY, hourBetween(2, 4));

    assertThat(beforeDawn).isGreaterThan(afternoon);
  }

  @Test
  void isWindierOnTheCoast() {
    var coastal =
        average(
            generator.generate(ID, COASTAL, START, END, QUARTER_HOUR),
            MetricType.WIND_SPEED,
            r -> true);
    var inland =
        average(
            generator.generate(ID, INLAND, START, END, QUARTER_HOUR),
            MetricType.WIND_SPEED,
            r -> true);

    assertThat(coastal).isGreaterThan(inland + 5);
  }

  @Test
  void generatesASingleMomentForLiveReadings() {
    var now = Instant.parse("2026-11-28T15:00:00Z");

    var readings = generator.generateAt(ID, INLAND, now);

    assertThat(readings)
        .extracting(MetricReading::type)
        .containsExactly(MetricType.TEMPERATURE, MetricType.HUMIDITY, MetricType.WIND_SPEED);
    assertThat(readings).allMatch(reading -> reading.recordedAt().equals(now));
  }

  private static List<Double> values(List<MetricReading> readings, MetricType type) {
    return readings.stream().filter(r -> r.type() == type).map(MetricReading::value).toList();
  }

  private static double average(
      List<MetricReading> readings, MetricType type, Predicate<MetricReading> filter) {
    return readings.stream()
        .filter(r -> r.type() == type)
        .filter(filter)
        .mapToDouble(MetricReading::value)
        .average()
        .orElseThrow();
  }

  private static Predicate<MetricReading> hourBetween(int fromHour, int toHour) {
    return reading -> {
      var hour = reading.recordedAt().atZone(ZoneOffset.UTC).getHour();
      return hour >= fromHour && hour < toHour;
    };
  }
}
