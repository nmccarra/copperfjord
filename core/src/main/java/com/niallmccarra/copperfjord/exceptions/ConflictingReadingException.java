package com.niallmccarra.copperfjord.exceptions;

import com.niallmccarra.copperfjord.model.reading.ReadingConflict;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Readings that are already stored with a different value. Sending the same value again is a safe
 * retry; a different value means something is wrong, for example two devices sharing a sensor ID,
 * so nothing from the write is stored. The web adapter returns 409 Conflict.
 */
public class ConflictingReadingException extends RuntimeException {

  private final List<ReadingConflict> conflicts;

  public ConflictingReadingException(List<ReadingConflict> conflicts) {
    super(describe(conflicts));
    this.conflicts = List.copyOf(conflicts);
  }

  public List<ReadingConflict> conflicts() {
    return conflicts;
  }

  private static String describe(List<ReadingConflict> conflicts) {
    if (conflicts.isEmpty()) {
      throw new IllegalArgumentException("At least one conflict is required");
    }
    return "Already stored with a different value: "
        + conflicts.stream()
            .map(conflict ->
                "%s for sensor %d at %s (stored %s, sent %s)"
                    .formatted(
                        conflict.metric().apiName(),
                        conflict.sensorId().value(),
                        conflict.recordedAt(),
                        conflict.storedValue(),
                        conflict.sentValue()))
            .collect(Collectors.joining("; "));
  }
}
