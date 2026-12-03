package com.niallmccarra.copperfjord.model.statistic;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.niallmccarra.copperfjord.exceptions.InvalidQueryException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class StatisticTest {

  @ParameterizedTest
  @CsvSource({"min, MIN", "MAX, MAX", "avg, AVG"})
  void findsAStatisticByNameIgnoringCase(String name, Statistic expected) {
    assertThat(Statistic.fromName(name)).isEqualTo(expected);
  }

  @Test
  void hasALowercaseApiName() {
    assertThat(Statistic.AVG.apiName()).isEqualTo("avg");
  }

  @Test
  void rejectsAnUnknownNameListingTheValidOnes() {
    assertThatExceptionOfType(InvalidQueryException.class)
        .isThrownBy(() -> Statistic.fromName("median"))
        .withMessage("Unknown statistic 'median'; expected one of min, max, avg");
  }
}
