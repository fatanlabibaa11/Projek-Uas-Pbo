package com.smarthome.d02.service;

import com.smarthome.d02.model.EnvironmentCondition;

/**
 * Kontrak layanan simulasi sensor lingkungan per ruangan (KF-05) untuk implementasi tahap berikutnya.
 * <p>
 * Panduan integrasi:
 * <ul>
 *   <li>Perbarui nilai {@link EnvironmentCondition} milik {@link com.smarthome.d02.model.Room}.</li>
 *   <li>Setelah nilai disimpan, panggil {@link AutomationService#evaluateRulesForRoom(Long)}
 *       sesuai Sequence Diagram 2 dan Activity Diagram 2.</li>
 * </ul>
 */
public interface SensorSimulationService {

    EnvironmentCondition getEnvironmentByRoom(Long roomId);

    EnvironmentCondition updateEnvironmentCondition(
            Long roomId, double temperature, double lightIntensity, boolean personPresent);
}
