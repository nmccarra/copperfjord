package com.niallmccarra.copperfjord.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.Generated;

/** JPA mapping of the {@code sensor} table. Kept in the adapter, separate from the domain. */
@Entity
@Table(name = "sensor")
public class SensorEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, unique = true, length = 100)
  private String name;

  @Column(nullable = false)
  private double latitude;

  @Column(nullable = false)
  private double longitude;

  /** Set by the database default on insert; Hibernate reads it back after the insert. */
  @Generated
  @Column(name = "created_at", insertable = false, updatable = false)
  private Instant createdAt;

  protected SensorEntity() {}

  public SensorEntity(String name, double latitude, double longitude) {
    this.name = name;
    this.latitude = latitude;
    this.longitude = longitude;
  }

  public Long getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public double getLatitude() {
    return latitude;
  }

  public double getLongitude() {
    return longitude;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
