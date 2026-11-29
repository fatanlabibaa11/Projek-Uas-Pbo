package com.smarthome.d02.service;

import com.smarthome.d02.model.AutomationRule;
import com.smarthome.d02.model.SmartDevice;
import java.util.List;

/**
 * Kontrak layanan otomatisasi berbasis kondisi sensor dan mode hemat energi (KF-06).
 */
public interface AutomationService {

    List<AutomationRule> getAllRules();

    AutomationRule getRuleById(Long ruleId);

    AutomationRule createRule(String ruleName, String condition, String action, Long roomId, List<Long> targetDeviceIds);

    AutomationRule updateRule(
            Long ruleId,
            String ruleName,
            String condition,
            String action,
            Long roomId,
            List<Long> targetDeviceIds,
            boolean active);

    AutomationRule toggleRule(Long ruleId, boolean active);

    void deleteRule(Long ruleId);

    List<AutomationRule> evaluateRulesForRoom(Long roomId);

    boolean isEnergySavingModeActive();

    void setEnergySavingMode(boolean active);

    List<SmartDevice> applyEnergySavingNow();
}