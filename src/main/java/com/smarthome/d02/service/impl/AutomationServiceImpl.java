package com.smarthome.d02.service.impl;

import com.smarthome.d02.exception.ResourceNotFoundException;
import com.smarthome.d02.exception.ValidationException;
import com.smarthome.d02.model.AutomationRule;
import com.smarthome.d02.model.EnergyMonitor;
import com.smarthome.d02.model.EnergySettings;
import com.smarthome.d02.model.EnvironmentCondition;
import com.smarthome.d02.model.Room;
import com.smarthome.d02.model.SmartDevice;
import com.smarthome.d02.repository.AutomationRuleRepository;
import com.smarthome.d02.repository.EnergySettingsRepository;
import com.smarthome.d02.repository.RoomRepository;
import com.smarthome.d02.repository.SmartDeviceRepository;
import com.smarthome.d02.service.ActivityHistoryService;
import com.smarthome.d02.service.AutomationService;
import com.smarthome.d02.service.EnergyService;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implementasi Automation Engine dan Mode Hemat Energi (KF-06).
 * <p>
 * <strong>Urutan Evaluasi dan Resolusi Konflik (sesuai Activity Diagram laporan):</strong>
 * <ol>
 *   <li>Seluruh aturan otomatisasi aktif pada ruangan dievaluasi terlebih dahulu menggunakan
 *       {@link AutomationRule#evaluate(EnvironmentCondition)} dan {@link AutomationRule#runAction()}.</li>
 *   <li>Apabila Mode Hemat Energi aktif, {@link EnergyMonitor#applyEnergySaving(List)} dieksekusi
 *       setelahnya sehingga <strong>Mode Hemat Energi memiliki prioritas akhir</strong> untuk mematikan
 *       perangkat tidak diperlukan (termasuk ketika ruangan tidak ditempati) apabila terjadi konflik
 *       dengan aturan otomatisasi yang menyalakan perangkat.</li>
 * </ol>
 */
@Service
@Transactional
public class AutomationServiceImpl implements AutomationService {

    private static final Set<String> VALID_ACTIONS = Set.of("TURN_ON", "TURN_OFF");
    private static final Set<String> NUMERIC_OPERATORS = Set.of(">", ">=", "<", "<=", "==", "!=");
    private static final Set<String> BOOLEAN_OPERATORS = Set.of("==", "!=");

    private final AutomationRuleRepository automationRuleRepository;
    private final RoomRepository roomRepository;
    private final SmartDeviceRepository smartDeviceRepository;
    private final EnergySettingsRepository energySettingsRepository;
    private final EnergyService energyService;
    private final ActivityHistoryService activityHistoryService;

    private final AtomicBoolean energySavingModeActive = new AtomicBoolean(false);

    public AutomationServiceImpl(
            AutomationRuleRepository automationRuleRepository,
            RoomRepository roomRepository,
            SmartDeviceRepository smartDeviceRepository,
            EnergySettingsRepository energySettingsRepository,
            EnergyService energyService,
            ActivityHistoryService activityHistoryService) {
        this.automationRuleRepository = automationRuleRepository;
        this.roomRepository = roomRepository;
        this.smartDeviceRepository = smartDeviceRepository;
        this.energySettingsRepository = energySettingsRepository;
        this.energyService = energyService;
        this.activityHistoryService = activityHistoryService;
    }

    @PostConstruct
    void loadEnergySavingMode() {
        energySettingsRepository.findById(EnergySettings.SETTINGS_ID)
                .ifPresent(settings -> energySavingModeActive.set(settings.isEnergySavingModeActive()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<AutomationRule> getAllRules() {
        return automationRuleRepository.findAllWithDetails();
    }

    @Override
    @Transactional(readOnly = true)
    public AutomationRule getRuleById(Long ruleId) {
        return automationRuleRepository.findByIdWithDetails(ruleId)
                .orElseThrow(() -> new ResourceNotFoundException("Aturan otomatisasi dengan ID " + ruleId + " tidak ditemukan."));
    }

    @Override
    public AutomationRule createRule(
            String ruleName, String condition, String action, Long roomId, List<Long> targetDeviceIds) {
        String normalizedCondition = validateAndNormalizeCondition(condition);
        String normalizedAction = validateAndNormalizeAction(action);
        String cleanName = validateRuleName(ruleName);

        Room room = findRoomOrThrow(roomId);
        List<SmartDevice> targetDevices = resolveAndValidateTargetDevices(room, targetDeviceIds);

        AutomationRule rule = new AutomationRule(cleanName, normalizedCondition, normalizedAction, room, targetDevices);
        AutomationRule saved = automationRuleRepository.save(rule);

        activityHistoryService.recordSystemActivity(
                "AUTOMATION",
                "Aturan otomatisasi \"" + saved.getRuleName() + "\" dibuat (" + saved.getCondition()
                        + " -> " + saved.getAction() + ")",
                room.getRoomName(),
                room.getRoomId()
        );
        return saved;
    }

    @Override
    public AutomationRule updateRule(
            Long ruleId,
            String ruleName,
            String condition,
            String action,
            Long roomId,
            List<Long> targetDeviceIds,
            boolean active) {
        AutomationRule rule = automationRuleRepository.findByIdWithDetails(ruleId)
                .orElseThrow(() -> new ResourceNotFoundException("Aturan otomatisasi dengan ID " + ruleId + " tidak ditemukan."));

        String cleanName = validateRuleName(ruleName);
        String normalizedCondition = validateAndNormalizeCondition(condition);
        String normalizedAction = validateAndNormalizeAction(action);

        Room room = findRoomOrThrow(roomId);
        List<SmartDevice> targetDevices = resolveAndValidateTargetDevices(room, targetDeviceIds);

        rule.setRuleName(cleanName);
        rule.setCondition(normalizedCondition);
        rule.setAction(normalizedAction);
        rule.setRoom(room);
        rule.setActive(active);
        rule.clearTargetDevices();
        targetDevices.forEach(rule::addTargetDevice);

        AutomationRule saved = automationRuleRepository.save(rule);
        activityHistoryService.recordSystemActivity(
                "AUTOMATION",
                "Aturan otomatisasi \"" + saved.getRuleName() + "\" diperbarui",
                room.getRoomName(),
                room.getRoomId()
        );
        return saved;
    }

    @Override
    public AutomationRule toggleRule(Long ruleId, boolean active) {
        AutomationRule rule = automationRuleRepository.findByIdWithDetails(ruleId)
                .orElseThrow(() -> new ResourceNotFoundException("Aturan otomatisasi dengan ID " + ruleId + " tidak ditemukan."));

        rule.setActive(active);
        AutomationRule saved = automationRuleRepository.save(rule);

        String roomName = saved.getRoom() != null ? saved.getRoom().getRoomName() : "Sistem";
        activityHistoryService.recordSystemActivity(
                "AUTOMATION",
                "Aturan otomatisasi \"" + saved.getRuleName() + "\" " + (active ? "diaktifkan" : "dinonaktifkan"),
                roomName,
                saved.getRoom() != null ? saved.getRoom().getRoomId() : null
        );
        return saved;
    }

    @Override
    public void deleteRule(Long ruleId) {
        AutomationRule rule = automationRuleRepository.findByIdWithDetails(ruleId)
                .orElseThrow(() -> new ResourceNotFoundException("Aturan otomatisasi dengan ID " + ruleId + " tidak ditemukan."));

        String roomName = rule.getRoom() != null ? rule.getRoom().getRoomName() : "Sistem";
        String ruleName = rule.getRuleName();

        rule.clearTargetDevices();
        automationRuleRepository.delete(rule);

        activityHistoryService.recordSystemActivity(
                "AUTOMATION",
                "Aturan otomatisasi \"" + ruleName + "\" dihapus",
                roomName,
                rule.getRoom() != null ? rule.getRoom().getRoomId() : null
        );
    }

    @Override
    public List<AutomationRule> evaluateRulesForRoom(Long roomId) {
        Room room = findRoomOrThrow(roomId);
        EnvironmentCondition env = room.getEnvironmentCondition();
        if (env == null) {
            return List.of();
        }

        List<AutomationRule> activeRules = automationRuleRepository.findActiveByRoomIdWithDetails(roomId);
        List<AutomationRule> triggeredRules = new ArrayList<>();

        // Tahap 1: Evaluasi seluruh aturan otomatisasi aktif untuk ruangan ini
        for (AutomationRule rule : activeRules) {
            if (!rule.evaluate(env)) {
                continue;
            }

            Map<Long, Boolean> previousStatuses = new LinkedHashMap<>();
            for (SmartDevice device : rule.getTargetDevices()) {
                previousStatuses.put(device.getDeviceId(), device.getStatus());
            }

            rule.runAction();
            triggeredRules.add(rule);

            for (SmartDevice device : rule.getTargetDevices()) {
                boolean wasOn = Boolean.TRUE.equals(previousStatuses.get(device.getDeviceId()));
                if (wasOn != device.getStatus()) {
                    smartDeviceRepository.save(device);
                    String actionLabel = device.getStatus() ? "dinyalakan" : "dimatikan";
                    String description = device.getDeviceName() + " " + actionLabel
                            + " otomatis oleh aturan \"" + rule.getRuleName() + "\" (" + rule.getCondition() + ")";
                    activityHistoryService.recordAutomationActivity(description, device, rule);
                }
            }
        }

        // Tahap 2: Resolusi konflik — Mode Hemat Energi memiliki prioritas akhir
        if (energySavingModeActive.get()) {
            List<SmartDevice> roomDevices = smartDeviceRepository.findAll().stream().filter(d -> d.getRoom() != null && roomId.equals(d.getRoom().getRoomId())).toList();
            applyEnergySavingToDevices(roomDevices);
        }

        return triggeredRules;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isEnergySavingModeActive() {
        return energySavingModeActive.get();
    }

    @Override
    public void setEnergySavingMode(boolean active) {
        boolean previous = energySavingModeActive.get();
        EnergySettings settings = energySettingsRepository.findById(EnergySettings.SETTINGS_ID)
                .orElseGet(() -> new EnergySettings(energyService.getTariffPerKwh()));
        settings.setEnergySavingModeActive(active);
        energySettingsRepository.save(settings);
        if (previous != active) {
            activityHistoryService.recordSystemActivity(
                    "ENERGY_SAVING",
                    "Mode Hemat Energi " + (active ? "diaktifkan" : "dinonaktifkan"),
                    "Semua Ruangan"
            );
        }
        if (active) {
            applyEnergySavingNow();
        }
        energySavingModeActive.set(active);
    }

    @Override
    public List<SmartDevice> applyEnergySavingNow() {
        List<SmartDevice> allDevices = smartDeviceRepository.findAll();
        return applyEnergySavingToDevices(allDevices);
    }

    private List<SmartDevice> applyEnergySavingToDevices(List<SmartDevice> devices) {
        EnergyMonitor energyMonitor = new EnergyMonitor(energyService.getTariffPerKwh());
        List<SmartDevice> turnedOffDevices = energyMonitor.applyEnergySaving(devices);

        for (SmartDevice device : turnedOffDevices) {
            smartDeviceRepository.save(device);
            boolean unoccupied = device.getRoom() != null
                    && device.getRoom().getEnvironmentCondition() != null
                    && !device.getRoom().getEnvironmentCondition().isPersonPresent();
            String reason = unoccupied
                    ? "ruangan tidak ditempati"
                    : "perangkat non-esensial saat Mode Hemat Energi aktif";
            String description = device.getDeviceName() + " dimatikan oleh Mode Hemat Energi (" + reason + ")";
            activityHistoryService.recordDeviceActivity("ENERGY_SAVING", description, device);
        }
        return turnedOffDevices;
    }

    private Room findRoomOrThrow(Long roomId) {
        if (roomId == null) {
            throw new ValidationException("Ruangan untuk aturan otomatisasi wajib dipilih.");
        }
        return roomRepository.findById(roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Ruangan dengan ID " + roomId + " tidak ditemukan."));
    }

    private List<SmartDevice> resolveAndValidateTargetDevices(Room room, List<Long> targetDeviceIds) {
        if (targetDeviceIds == null || targetDeviceIds.isEmpty()) {
            throw new ValidationException("Minimal satu perangkat target wajib dipilih untuk aturan otomatisasi.");
        }

        List<SmartDevice> resolved = new ArrayList<>();
        for (Long deviceId : targetDeviceIds.stream().distinct().toList()) {
            SmartDevice device = smartDeviceRepository.findById(deviceId)
                    .orElseThrow(() -> new ResourceNotFoundException("Perangkat dengan ID " + deviceId + " tidak ditemukan."));
            if (device.getRoom() == null || !device.getRoom().getRoomId().equals(room.getRoomId())) {
                throw new ValidationException(
                        "Perangkat \"" + device.getDeviceName() + "\" tidak berada di ruangan " + room.getRoomName() + ".");
            }
            resolved.add(device);
        }
        return resolved;
    }

    private String validateRuleName(String ruleName) {
        if (ruleName == null || ruleName.trim().isEmpty()) {
            throw new ValidationException("Nama aturan otomatisasi wajib diisi.");
        }
        String trimmed = ruleName.trim();
        if (trimmed.length() > 100) {
            throw new ValidationException("Nama aturan otomatisasi maksimal 100 karakter.");
        }
        return trimmed;
    }

    private String validateAndNormalizeAction(String action) {
        if (action == null || action.trim().isEmpty()) {
            throw new ValidationException("Tindakan aturan otomatisasi wajib dipilih.");
        }
        String normalized = action.trim().toUpperCase(Locale.ROOT);
        if ("ON".equals(normalized)) {
            normalized = "TURN_ON";
        } else if ("OFF".equals(normalized)) {
            normalized = "TURN_OFF";
        }
        if (!VALID_ACTIONS.contains(normalized)) {
            throw new ValidationException("Tindakan aturan tidak valid. Gunakan TURN_ON atau TURN_OFF.");
        }
        return normalized;
    }

    private String validateAndNormalizeCondition(String condition) {
        if (condition == null || condition.trim().isEmpty()) {
            throw new ValidationException("Kondisi sensor wajib diisi.");
        }
        String normalized = condition.trim().toUpperCase(Locale.ROOT);
        if ("DARK".equals(normalized) || "IS_DARK".equals(normalized)) {
            return "DARK == TRUE";
        }

        String[] parts = normalized.split("\\s+");
        if (parts.length != 3) {
            throw new ValidationException(
                    "Format kondisi tidak valid. Contoh yang benar: TEMPERATURE > 30, LIGHT < 100, atau PERSON == FALSE.");
        }

        String metric = parts[0];
        String operator = parts[1];
        String valueRaw = parts[2];

        return switch (metric) {
            case "TEMPERATURE", "TEMP", "SUHU" -> {
                validateNumericCondition(operator, valueRaw, EnvironmentCondition.MIN_TEMPERATURE,
                        EnvironmentCondition.MAX_TEMPERATURE, "Suhu");
                yield "TEMPERATURE " + operator + " " + valueRaw;
            }
            case "LIGHT", "LIGHT_INTENSITY", "CAHAYA" -> {
                validateNumericCondition(operator, valueRaw, EnvironmentCondition.MIN_LIGHT_INTENSITY,
                        EnvironmentCondition.MAX_LIGHT_INTENSITY, "Intensitas cahaya");
                yield "LIGHT " + operator + " " + valueRaw;
            }
            case "PERSON", "PERSON_PRESENT", "ORANG" -> {
                validateBooleanCondition(operator, valueRaw);
                yield "PERSON " + operator + " " + valueRaw;
            }
            case "DARK", "IS_DARK" -> {
                validateBooleanCondition(operator, valueRaw);
                yield "DARK " + operator + " " + valueRaw;
            }
            default -> throw new ValidationException(
                    "Sensor tidak dikenali: " + metric + ". Gunakan TEMPERATURE, LIGHT, DARK, atau PERSON.");
        };
    }

    private void validateNumericCondition(String operator, String valueRaw, double min, double max, String label) {
        if (!NUMERIC_OPERATORS.contains(operator)) {
            throw new ValidationException("Operator numerik tidak valid: " + operator + ". Gunakan >, >=, <, <=, ==, atau !=.");
        }
        double value;
        try {
            value = Double.parseDouble(valueRaw);
        } catch (NumberFormatException ex) {
            throw new ValidationException("Nilai batas untuk " + label + " harus berupa angka.");
        }
        if (Double.isNaN(value) || value < min || value > max) {
            throw new ValidationException(label + " harus berada di antara " + min + " dan " + max + ".");
        }
    }

    private void validateBooleanCondition(String operator, String valueRaw) {
        if (!BOOLEAN_OPERATORS.contains(operator)) {
            throw new ValidationException("Operator boolean tidak valid: " + operator + ". Gunakan == atau !=.");
        }
        if (!"TRUE".equals(valueRaw) && !"FALSE".equals(valueRaw)) {
            throw new ValidationException("Nilai kondisi boolean harus TRUE atau FALSE.");
        }
    }
}