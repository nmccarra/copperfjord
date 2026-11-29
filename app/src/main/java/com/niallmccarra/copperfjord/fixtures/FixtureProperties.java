package com.niallmccarra.copperfjord.fixtures;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Settings for the demo data, under {@code fixtures.*}, used only with the {@code fixtures}
 * profile.
 *
 * @param historyDays how many days of past readings to load on first start
 * @param interval how often each sensor reports
 * @param seed random seed, so every run produces the same data
 */
@ConfigurationProperties("fixtures")
record FixtureProperties(
    @DefaultValue("60") int historyDays,
    @DefaultValue("15m") Duration interval,
    @DefaultValue("42") long seed) {}
