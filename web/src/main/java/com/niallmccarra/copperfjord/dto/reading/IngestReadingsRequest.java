package com.niallmccarra.copperfjord.dto.reading;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.OffsetDateTime;
import java.util.Map;

/**
 * Request body for submitting readings: the moment they were taken and one value per metric, for
 * example {@code {"recordedAt": "2026-11-28T14:00:00Z", "metrics": {"temperature": 9.4}}}.
 *
 * <p>Checks only shape. {@code OffsetDateTime} means a timestamp without an offset is rejected as
 * ambiguous. Metric names, value ranges and the time rules are checked by the domain.
 */
public record IngestReadingsRequest(
    @NotNull OffsetDateTime recordedAt, @NotEmpty Map<String, @NotNull Double> metrics) {}
