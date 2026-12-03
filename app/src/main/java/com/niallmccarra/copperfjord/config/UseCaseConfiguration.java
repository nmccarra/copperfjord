package com.niallmccarra.copperfjord.config;

import com.niallmccarra.copperfjord.repository.MetricStatisticsRepository;
import com.niallmccarra.copperfjord.repository.ReadingRepository;
import com.niallmccarra.copperfjord.repository.SensorRepository;
import com.niallmccarra.copperfjord.service.MetricsQueryService;
import com.niallmccarra.copperfjord.service.ReadingIngestionService;
import com.niallmccarra.copperfjord.service.SensorRegistrationService;
import com.niallmccarra.copperfjord.service.SensorRetrievalService;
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
  SensorRegistrationService sensorRegistrationService(SensorRepository sensors) {
    return new SensorRegistrationService(sensors);
  }

  @Bean
  SensorRetrievalService sensorRetrievalService(SensorRepository sensors) {
    return new SensorRetrievalService(sensors);
  }

  @Bean
  ReadingIngestionService readingIngestionService(
      SensorRepository sensors,
      ReadingRepository readings,
      Clock clock,
      IngestionProperties properties) {
    return new ReadingIngestionService(sensors, readings, clock, properties.toLimits());
  }

  @Bean
  MetricsQueryService metricsQueryService(
      SensorRepository sensors, MetricStatisticsRepository statistics, Clock clock) {
    return new MetricsQueryService(sensors, statistics, clock);
  }

  /** UTC system time. Tests can replace it with a fixed clock. */
  @Bean
  Clock clock() {
    return Clock.systemUTC();
  }
}
