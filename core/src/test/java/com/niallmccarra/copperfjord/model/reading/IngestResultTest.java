package com.niallmccarra.copperfjord.model.reading;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.api.Test;

class IngestResultTest {

  @Test
  void anyInsertedIsTrueOnlyWhenSomethingWasStored() {
    assertThat(new IngestResult(1, 2).anyInserted()).isTrue();
    assertThat(new IngestResult(0, 2).anyInserted()).isFalse();
  }

  @Test
  void rejectsNegativeCounts() {
    assertThatIllegalArgumentException().isThrownBy(() -> new IngestResult(-1, 0));
    assertThatIllegalArgumentException().isThrownBy(() -> new IngestResult(0, -1));
  }
}
