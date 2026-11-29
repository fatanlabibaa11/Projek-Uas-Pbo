package com.smarthome.d02.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Merepresentasikan aturan otomatisasi berbasis kondisi lingkungan (Asosiasi 0..* ke 1..* SmartDevice
 * dan Dependensi terhadap EnvironmentCondition).
 */
@Entity
@Table(name = "automation_rules")
public class AutomationRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long ruleId;

    @Column(nullable = false, length = 100)
    private String ruleName;

    @Column(name = "rule_condition", nullable = false, length = 120)
    private String condition;

    @Column(name = "rule_action", nullable = false, length = 60)
    private String action;

    @Column(nullable = false)
    private boolean active = true;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "room_id")
    private Room room;

    @ManyToMany
    @JoinTable(
            name = "automation_rule_devices",
            joinColumns = @JoinColumn(name = "rule_id"),
            inverseJoinColumns = @JoinColumn(name = "device_id")
    )
    private List<SmartDevice> targetDevices = new ArrayList<>();

    public AutomationRule() {
    }

    public AutomationRule(String ruleName, String condition, String action, Room room, List<SmartDevice> targetDevices) {
        setRuleName(ruleName);
        setCondition(condition);
        setAction(action);
        this.room = room;
        if (targetDevices != null) {
            this.targetDevices.addAll(targetDevices);
        }
    }

    public Long getRuleId() {
        return ruleId;
    }

    public String getRuleName() {
        return ruleName;
    }

    public void setRuleName(String ruleName) {
        if (ruleName == null || ruleName.trim().isEmpty()) {
            throw new IllegalArgumentException("Nama aturan otomatisasi tidak boleh kosong.");
        }
        this.ruleName = ruleName.trim();
    }

    public String getCondition() {
        return condition;
    }

    public void setCondition(String condition) {
        if (condition == null || condition.trim().isEmpty()) {
            throw new IllegalArgumentException("Kondisi aturan tidak boleh kosong.");
        }
        this.condition = condition.trim();
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        if (action == null || action.trim().isEmpty()) {
            throw new IllegalArgumentException("Aksi aturan tidak boleh kosong.");
        }
        this.action = action.trim().toUpperCase(Locale.ROOT);
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public Room getRoom() {
        return room;
    }

    public void setRoom(Room room) {
        this.room = room;
    }

    public List<SmartDevice> getTargetDevices() {
        return Collections.unmodifiableList(targetDevices);
    }

    public void addTargetDevice(SmartDevice device) {
        if (device != null && !targetDevices.contains(device)) {
            targetDevices.add(device);
        }
    }

    public void removeTargetDevice(SmartDevice device) {
        if (device != null) {
            targetDevices.remove(device);
        }
    }

    public void clearTargetDevices() {
        targetDevices.clear();
    }

    /**
     * Mengevaluasi apakah kondisi lingkungan memenuhi ekspresi aturan saat ini.
     * Format ekspresi yang didukung: "TEMPERATURE > 30", "LIGHT < 100", "DARK == TRUE", "PERSON == FALSE".
     */
    public boolean evaluate(EnvironmentCondition env) {
        if (!active || env == null || condition == null) {
            return false;
        }
        String normalized = condition.trim().toUpperCase(Locale.ROOT);
        if ("DARK".equals(normalized) || "IS_DARK".equals(normalized)) {
            return env.isDark();
        }

        String[] parts = normalized.split("\\s+");
        if (parts.length != 3) {
            return false;
        }
        String metric = parts[0];
        String operator = parts[1];
        String thresholdRaw = parts[2];

        return switch (metric) {
            case "TEMPERATURE", "TEMP", "SUHU" -> compareNumeric(env.getTemperature(), operator, thresholdRaw);
            case "LIGHT", "LIGHT_INTENSITY", "CAHAYA" -> compareNumeric(env.getLightIntensity(), operator, thresholdRaw);
            case "PERSON", "PERSON_PRESENT", "ORANG" -> compareBoolean(env.isPersonPresent(), operator, thresholdRaw);
            case "DARK", "IS_DARK" -> compareBoolean(env.isDark(), operator, thresholdRaw);
            default -> false;
        };
    }

    /**
     * Menjalankan aksi aturan secara polimorfik terhadap seluruh perangkat target.
     */
    public void runAction() {
        if (!active || targetDevices.isEmpty()) {
            return;
        }
        boolean turnOff = "TURN_OFF".equalsIgnoreCase(action) || "OFF".equalsIgnoreCase(action);
        for (SmartDevice device : targetDevices) {
            if (turnOff) {
                device.turnOff();
            } else {
                device.turnOn();
            }
        }
    }

    private boolean compareNumeric(double actualValue, String operator, String thresholdRaw) {
        try {
            double threshold = Double.parseDouble(thresholdRaw);
            return switch (operator) {
                case ">" -> actualValue > threshold;
                case ">=" -> actualValue >= threshold;
                case "<" -> actualValue < threshold;
                case "<=" -> actualValue <= threshold;
                case "==", "=" -> Double.compare(actualValue, threshold) == 0;
                case "!=" -> Double.compare(actualValue, threshold) != 0;
                default -> false;
            };
        } catch (NumberFormatException ex) {
            return false;
        }
    }

    private boolean compareBoolean(boolean actualValue, String operator, String expectedRaw) {
        if (!"==".equals(operator) && !"=".equals(operator) && !"!=".equals(operator)) {
            return false;
        }
        boolean expected = Boolean.parseBoolean(expectedRaw);
        return "!=".equals(operator) ? actualValue != expected : actualValue == expected;
    }
}
