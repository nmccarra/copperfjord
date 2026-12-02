package com.niallmccarra.copperfjord.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

/** The application refuses to start unless at least one usable key is configured. */
class ApiKeyPropertiesTest {

  private final ApplicationContextRunner context =
      new ApplicationContextRunner().withUserConfiguration(Properties.class);

  @Test
  void failsToStartWithoutAKey() {
    context.run(started ->
        assertThat(started)
            .hasFailed()
            .getFailure()
            .rootCause()
            .hasMessageContaining("set at least one API key"));
  }

  @Test
  void failsToStartWithAShortKey() {
    context
        .withPropertyValues("copperfjord.security.api-keys=too-short")
        .run(started -> assertThat(started).hasFailed());
  }

  @Test
  void bindsACommaSeparatedListOfKeys() {
    context
        .withPropertyValues(
            "copperfjord.security.api-keys=first-key-0123456789,second-key-0123456789")
        .run(started ->
            assertThat(started.getBean(ApiKeyProperties.class).apiKeys())
                .containsExactly("first-key-0123456789", "second-key-0123456789"));
  }

  @Configuration(proxyBeanMethods = false)
  @EnableConfigurationProperties(ApiKeyProperties.class)
  static class Properties {}
}
