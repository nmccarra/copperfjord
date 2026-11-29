package com.niallmccarra.copperfjord;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class CopperfjordApplicationTests {

  @Test
  void contextLoads() {}
}
