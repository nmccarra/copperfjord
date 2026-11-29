package com.niallmccarra.copperfjord.fixtures;

import static org.assertj.core.api.Assertions.assertThat;

import com.niallmccarra.copperfjord.persistence.TestcontainersConfiguration;
import com.niallmccarra.copperfjord.repository.SensorRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;

/** Without the {@code fixtures} profile, no demo data is loaded. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class FixturesOffByDefaultTest {

  @Autowired private ApplicationContext context;
  @Autowired private SensorRepository sensors;

  @Test
  void doesNotCreateTheLoaderOrAnyData() {
    assertThat(context.getBeansOfType(FixtureLoader.class)).isEmpty();
    assertThat(sensors.findAll()).noneMatch(sensor -> sensor.name().equals("Salthill Promenade"));
  }
}
