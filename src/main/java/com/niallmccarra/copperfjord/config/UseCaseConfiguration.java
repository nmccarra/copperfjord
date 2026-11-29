package com.niallmccarra.copperfjord.config;

import com.niallmccarra.copperfjord.application.FindSensors;
import com.niallmccarra.copperfjord.application.IngestReadings;
import com.niallmccarra.copperfjord.application.RegisterSensor;
import com.niallmccarra.copperfjord.application.port.ReadingStore;
import com.niallmccarra.copperfjord.application.port.SensorStore;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Creates the use cases as Spring beans. The use cases themselves are plain classes with no
 * framework annotations, so the core stays independent of Spring.
 */
@Configuration(proxyBeanMethods = false)
class UseCaseConfiguration {

  @Bean
  RegisterSensor registerSensor(SensorStore sensors) {
    return new RegisterSensor(sensors);
  }

  @Bean
  FindSensors findSensors(SensorStore sensors) {
    return new FindSensors(sensors);
  }

  @Bean
  IngestReadings ingestReadings(SensorStore sensors, ReadingStore readings, Clock clock) {
    return new IngestReadings(sensors, readings, clock);
  }

  /** UTC system time. Tests can replace it with a fixed clock. */
  @Bean
  Clock clock() {
    return Clock.systemUTC();
  }
}
