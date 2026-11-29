package com.smarthome.d02.repository;

import com.smarthome.d02.model.EnergySettings;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface EnergySettingsRepository extends JpaRepository<EnergySettings, Long> {
}
