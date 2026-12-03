package com.niallmccarra.copperfjord.persistence.sensor;

import com.niallmccarra.copperfjord.persistence.entity.SensorEntity;
import org.springframework.data.jpa.repository.JpaRepository;

interface SpringDataSensorRepository extends JpaRepository<SensorEntity, Long> {}
