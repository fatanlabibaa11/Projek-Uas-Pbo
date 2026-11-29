package com.smarthome.d02.service;

import com.smarthome.d02.model.AutomationRule;
import java.util.List;

/**
 * Kontrak layanan otomatisasi berbasis kondisi sensor dan mode hemat energi (KF-06)
 * untuk implementasi tahap berikutnya.
 * <p>
 * Panduan integrasi:
 * <ul>
 *   <li>Gunakan {@link AutomationRule#evaluate(com.smarthome.d02.model.EnvironmentCondition)} dan
 *       {@link AutomationRule#runAction()}.</li>
 *   <li>Bila mode hemat energi aktif, jalankan {@link com.smarthome.d02.model.EnergyMonitor#applyEnergySaving(List)}.</li>
 *   <li>Catat aksi yang dieksekusi via {@link ActivityHistoryService} dengan tipe {@code "AUTOMATION"}
 *       atau {@code "ENERGY_SAVING"}.</li>
 * </ul>
 */
public interface AutomationService {

    List<AutomationRule> getAllRules();

    AutomationRule createRule(String ruleName, String condition, String action, Long roomId, List<Long> targetDeviceIds);

    AutomationRule toggleRule(Long ruleId, boolean active);

    void deleteRule(Long ruleId);

    List<AutomationRule> evaluateRulesForRoom(Long roomId);

    boolean isEnergySavingModeActive();

    void setEnergySavingMode(boolean active);
}
