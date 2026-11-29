package com.niallmccarra.copperfjord.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

interface SpringDataSensorRepository extends JpaRepository<SensorEntity, Long> {}
