package com.niallmccarra.copperfjord.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

interface SensorJpaRepository extends JpaRepository<SensorEntity, Long> {}
