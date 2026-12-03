package com.niallmccarra.copperfjord.config;

import com.niallmccarra.copperfjord.repository.MetricStatisticsRepository;
import com.niallmccarra.copperfjord.repository.ReadingRepository;
import com.niallmccarra.copperfjord.repository.SensorRepository;
import com.niallmccarra.copperfjord.service.FindSensors;
import com.niallmccarra.copperfjord.service.IngestReadings;
import com.niallmccarra.copperfjord.service.QueryMetrics;
import com.niallmccarra.copperfjord.service.RegisterSensor;
import java.time.Clock;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Creates the use cases as Spring beans. The use cases themselves are plain classes with no
 * framework annotations, so the core stays independent of Spring.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(IngestionProperties.class)
class UseCaseConfiguration {

  @Bean
  RegisterSensor registerSensor(SensorRepository sensors) {
    return new RegisterSensor(sensors);
  }

  @Bean
  FindSensors findSensors(SensorRepository sensors) {
    return new FindSensors(sensors);
  }

  @Bean
  IngestReadings ingestReadings(
      SensorRepository sensors,
      ReadingRepository readings,
      Clock clock,
      IngestionProperties properties) {
    return new IngestReadings(sensors, readings, clock, properties.toLimits());
  }

  @Bean
  QueryMetrics queryMetrics(
      SensorRepository sensors, MetricStatisticsRepository statistics, Clock clock) {
    return new QueryMetrics(sensors, statistics, clock);
  }

  /** UTC system time. Tests can replace it with a fixed clock. */
  @Bean
  Clock clock() {
    return Clock.systemUTC();
  }
}
