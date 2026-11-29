package com.niallmccarra.copperfjord.fixtures;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Turns on scheduling only for the demo data, so normal runs have no background jobs. */
@Configuration(proxyBeanMethods = false)
@Profile("fixtures")
@EnableScheduling
class FixtureSchedulingConfiguration {}
