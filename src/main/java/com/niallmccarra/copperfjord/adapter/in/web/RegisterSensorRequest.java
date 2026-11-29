package com.niallmccarra.copperfjord.adapter.in.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Request body for registering a sensor. Checks only the shape of the request: fields present and
 * not blank. The domain enforces the rules (coordinate ranges, name length), so each rule lives in
 * one place.
 */
record RegisterSensorRequest(
    @NotBlank String name, @NotNull Double latitude, @NotNull Double longitude) {}
