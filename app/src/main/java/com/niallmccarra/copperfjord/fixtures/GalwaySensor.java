package com.niallmccarra.copperfjord.fixtures;

import com.niallmccarra.copperfjord.model.sensor.Coordinates;
import com.niallmccarra.copperfjord.model.sensor.NewSensor;
import java.util.List;

/**
 * A demo sensor location around Galway. Coastal sensors get milder temperatures and stronger wind.
 * Coordinates are approximate.
 */
record GalwaySensor(String name, Coordinates location, boolean coastal) {

  static final List<GalwaySensor> ALL =
      List.of(
          new GalwaySensor("Eyre Square", new Coordinates(53.274, -9.049), false),
          new GalwaySensor("Salthill Promenade", new Coordinates(53.259, -9.078), true),
          new GalwaySensor("University of Galway", new Coordinates(53.279, -9.061), false),
          new GalwaySensor("Galway Harbour", new Coordinates(53.270, -9.047), true),
          new GalwaySensor("Knocknacarra", new Coordinates(53.264, -9.110), true),
          new GalwaySensor("Renmore", new Coordinates(53.274, -9.020), false),
          new GalwaySensor("Terryland", new Coordinates(53.287, -9.048), false));

  NewSensor toNewSensor() {
    return new NewSensor(name, location);
  }
}
