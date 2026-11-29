package com.niallmccarra.copperfjord.fixtures;

import com.niallmccarra.copperfjord.repository.ReadingRepository;
import com.niallmccarra.copperfjord.repository.SensorRepository;
import com.niallmccarra.copperfjord.service.RegisterSensor;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Seeds the Galway demo sensors and their history on startup when the {@code fixtures} profile is
 * active. Does nothing if any sensor already exists, so restarts don't duplicate data.
 *
 * <p>Sensors are registered through the {@link RegisterSensor} use case. History goes straight to
 * the bulk {@link ReadingRepository#addAll} method: it's generated, valid data, and tens of
 * thousands of single ingestion calls would be far slower.
 */
@Component
@Profile("fixtures")
@EnableConfigurationProperties(FixtureProperties.class)
class FixtureLoader implements ApplicationRunner {

  private static final Logger log = LoggerFactory.getLogger(FixtureLoader.class);

  private final RegisterSensor registerSensor;
  private final SensorRepository sensors;
  private final ReadingRepository readings;
  private final Clock clock;
  private final FixtureProperties properties;
  private final ReadingGenerator generator;

  FixtureLoader(
      RegisterSensor registerSensor,
      SensorRepository sensors,
      ReadingRepository readings,
      Clock clock,
      FixtureProperties properties) {
    this.registerSensor = registerSensor;
    this.sensors = sensors;
    this.readings = readings;
    this.clock = clock;
    this.properties = properties;
    this.generator = new ReadingGenerator(properties.seed());
  }

  @Override
  public void run(ApplicationArguments args) {
    if (!sensors.findAll().isEmpty()) {
      log.info("Fixtures skipped: sensors already exist");
      return;
    }
    // Include the current interval, so the live job's next quarter-hour follows on without a gap.
    var end = alignToInterval(clock.instant(), properties.interval()).plus(properties.interval());
    var start = end.minus(Duration.ofDays(properties.historyDays()));
    var started = System.nanoTime();
    var total = 0;
    for (var galwaySensor : GalwaySensor.ALL) {
      var sensor = registerSensor.register(galwaySensor.toNewSensor());
      var history =
          generator.generate(sensor.id(), galwaySensor, start, end, properties.interval());
      readings.addAll(history);
      total += history.size();
    }
    log.info(
        "Fixtures loaded: {} sensors, {} readings from {} to {} in {} ms",
        GalwaySensor.ALL.size(),
        total,
        start,
        end,
        Duration.ofNanos(System.nanoTime() - started).toMillis());
  }

  /** The latest reporting time at or before {@code now}, for example 14:45 for 14:52. */
  static Instant alignToInterval(Instant now, Duration interval) {
    var step = interval.toSeconds();
    return Instant.ofEpochSecond(now.getEpochSecond() / step * step);
  }
}
