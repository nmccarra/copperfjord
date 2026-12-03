package com.niallmccarra.copperfjord.model.reading;

/**
 * The outcome of submitting readings: how many were stored, and how many were already stored with
 * the same value, for example because a sensor retried after a network error.
 */
public record IngestResult(int inserted, int duplicates) {

  public IngestResult {
    if (inserted < 0 || duplicates < 0) {
      throw new IllegalArgumentException(
          "Counts can't be negative: inserted %d, duplicates %d".formatted(inserted, duplicates));
    }
  }

  /** Whether any reading was stored by this submission. */
  public boolean anyInserted() {
    return inserted > 0;
  }
}
