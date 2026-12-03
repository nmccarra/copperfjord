package com.niallmccarra.copperfjord.controller;

import java.time.Instant;

/**
 * How many of the readings for the sensor at that moment were stored, and how many were already
 * stored with the same value.
 */
record IngestReadingsResponse(long sensorId, Instant recordedAt, int inserted, int duplicates) {}
