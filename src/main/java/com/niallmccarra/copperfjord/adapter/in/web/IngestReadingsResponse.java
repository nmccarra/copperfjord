package com.niallmccarra.copperfjord.adapter.in.web;

import java.time.Instant;

/** Confirms how many readings were stored for the sensor at that moment. */
record IngestReadingsResponse(long sensorId, Instant recordedAt, int stored) {}
