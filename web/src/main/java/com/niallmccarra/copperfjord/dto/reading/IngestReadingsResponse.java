package com.niallmccarra.copperfjord.dto.reading;

import java.time.Instant;

/**
 * How many of the readings for the sensor at that moment were stored, and how many were already
 * stored with the same value.
 */
public record IngestReadingsResponse(
    long sensorId, Instant recordedAt, int inserted, int duplicates) {}
