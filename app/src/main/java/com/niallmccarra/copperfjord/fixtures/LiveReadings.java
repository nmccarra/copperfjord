package com.niallmccarra.copperfjord.fixtures;

import com.niallmccarra.copperfjord.model.MetricReading;
import com.niallmccarra.copperfjord.model.MetricType;
import com.niallmccarra.copperfjord.repository.SensorRepository;
import com.niallmccarra.copperfjord.service.IngestReadings;
import java.time.Clock;
import java.util.EnumMap;
import java.util.Map;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Keeps the demo current: every 15 minutes, on the quarter-hour, each Galway sensor reports a new
 * reading. Readings go through the {@link IngestReadings} use case, so they pass the same
 * validation as real sensor data. Active only with the {@code fixtures} profile.
 */
@Component
@Profile("fixtures")
class LiveReadings {

  private static final Logger log = LoggerFactory.getLogger(LiveReadings.class);

  private final SensorRepository sensors;
  private final IngestReadings ingestReadings;
  private final Clock clock;
  private final FixtureProperties properties;
  private final ReadingGenerator generator;

  LiveReadings(
      SensorRepository sensors,
      IngestReadings ingestReadings,
      Clock clock,
      FixtureProperties properties) {
    this.sensors = sensors;
    this.ingestReadings = ingestReadings;
    this.clock = clock;
    this.properties = properties;
    this.generator = new ReadingGenerator(properties.seed());
  }

  /** Adds one reading per metric for each Galway sensor at the current quarter-hour. */
  @Scheduled(cron = "0 */15 * * * *", zone = "UTC")
  void addLiveReadings() {
    var now = FixtureLoader.alignToInterval(clock.instant(), properties.interval());
    var byName =
        GalwaySensor.ALL.stream().collect(Collectors.toMap(GalwaySensor::name, sensor -> sensor));
    var reported = 0;
    for (var sensor : sensors.findAll()) {
      var galwaySensor = byName.get(sensor.name());
      if (galwaySensor == null) {
        continue; // not a demo sensor
      }
      var readings = generator.generateAt(sensor.id(), galwaySensor, now);
      ingestReadings.ingest(sensor.id(), now, toMetrics(readings));
      reported++;
    }
    log.info("Live readings added for {} sensors at {}", reported, now);
  }

  private static Map<MetricType, Double> toMetrics(Iterable<MetricReading> readings) {
    var metrics = new EnumMap<MetricType, Double>(MetricType.class);
    readings.forEach(reading -> metrics.put(reading.type(), reading.value()));
    return metrics;
  }
}
