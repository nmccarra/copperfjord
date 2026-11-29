package com.niallmccarra.copperfjord.fixtures;

import com.niallmccarra.copperfjord.model.MetricReading;
import com.niallmccarra.copperfjord.model.MetricType;
import com.niallmccarra.copperfjord.model.SensorId;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Generates believable late-November weather for a Galway sensor. Deterministic: the same seed,
 * sensor and times always give the same readings, so demos and tests are repeatable.
 *
 * <p>The model, per reading:
 *
 * <ul>
 *   <li>Temperature: a base of about 9°C (milder on the coast), a daily cycle peaking at 15:00 with
 *       a 3°C swing, and small random noise.
 *   <li>Humidity: moves opposite to temperature, around 70 to 95%.
 *   <li>Wind speed: stronger on the coast, with a storm every ninth day from midday to 18:00.
 * </ul>
 *
 * <p>Times are UTC, which matches Irish time in winter.
 */
class ReadingGenerator {

  private static final double BASE_TEMPERATURE = 9.0;
  private static final double DAILY_SWING = 3.0;
  private static final double PEAK_HOUR = 15.0;
  private static final int STORM_EVERY_DAYS = 9;

  private final long seed;

  ReadingGenerator(long seed) {
    this.seed = seed;
  }

  /** Readings for every metric at each {@code interval} in {@code [from, to)}. */
  List<MetricReading> generate(
      SensorId sensorId, GalwaySensor sensor, Instant from, Instant to, Duration interval) {
    var random = new Random(seed ^ sensor.name().hashCode());
    var readings = new ArrayList<MetricReading>();
    for (var time = from; time.isBefore(to); time = time.plus(interval)) {
      readings.addAll(readingsAt(sensorId, sensor, time, random));
    }
    return readings;
  }

  /** One reading per metric at a single moment, for the live scheduled job. */
  List<MetricReading> generateAt(SensorId sensorId, GalwaySensor sensor, Instant time) {
    var random = new Random(seed ^ sensor.name().hashCode() ^ time.getEpochSecond());
    return readingsAt(sensorId, sensor, time, random);
  }

  private static List<MetricReading> readingsAt(
      SensorId sensorId, GalwaySensor sensor, Instant time, Random random) {
    var temperature = temperature(sensor, time, random);
    var humidity = humidity(temperature, random);
    var windSpeed = windSpeed(sensor, time, random);
    return List.of(
        new MetricReading(sensorId, MetricType.TEMPERATURE, round(temperature), time),
        new MetricReading(sensorId, MetricType.HUMIDITY, round(humidity), time),
        new MetricReading(sensorId, MetricType.WIND_SPEED, round(windSpeed), time));
  }

  private static double temperature(GalwaySensor sensor, Instant time, Random random) {
    var hour = hourOfDay(time);
    var dailyCycle = DAILY_SWING * Math.cos(2 * Math.PI * (hour - PEAK_HOUR) / 24);
    var coastalOffset = sensor.coastal() ? 0.5 : -0.5;
    return BASE_TEMPERATURE + coastalOffset + dailyCycle + random.nextGaussian() * 0.5;
  }

  private static double humidity(double temperature, Random random) {
    var humidity = 85 - 3 * (temperature - BASE_TEMPERATURE) + random.nextGaussian() * 2;
    return clamp(humidity, 60, 98);
  }

  private static double windSpeed(GalwaySensor sensor, Instant time, Random random) {
    var base = sensor.coastal() ? 25.0 : 15.0;
    var storm = isStorm(time) ? (sensor.coastal() ? 40.0 : 25.0) : 0.0;
    return clamp(base + storm + random.nextGaussian() * 4, 0, 150);
  }

  private static boolean isStorm(Instant time) {
    var day = time.atZone(ZoneOffset.UTC).toLocalDate().toEpochDay();
    var hour = hourOfDay(time);
    return day % STORM_EVERY_DAYS == 0 && hour >= 12 && hour < 18;
  }

  private static double hourOfDay(Instant time) {
    var utc = time.atZone(ZoneOffset.UTC);
    return utc.getHour() + utc.getMinute() / 60.0;
  }

  private static double clamp(double value, double min, double max) {
    return Math.max(min, Math.min(max, value));
  }

  private static double round(double value) {
    return Math.round(value * 10) / 10.0;
  }
}
