package com.niallmccarra.copperfjord;

import com.niallmccarra.copperfjord.persistence.TestcontainersConfiguration;
import org.springframework.boot.SpringApplication;

/**
 * Runs the app against a Testcontainers Postgres, without compose.yaml: `./gradlew bootTestRun`.
 */
public class TestCopperfjordApplication {

  public static void main(String[] args) {
    SpringApplication.from(CopperfjordApplication::main)
        .with(TestcontainersConfiguration.class)
        .run(args);
  }
}
