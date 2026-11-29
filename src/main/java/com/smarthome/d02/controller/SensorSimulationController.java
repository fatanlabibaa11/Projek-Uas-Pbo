package com.smarthome.d02.controller;

import com.smarthome.d02.exception.ResourceNotFoundException;
import com.smarthome.d02.exception.ValidationException;
import com.smarthome.d02.model.AutomationRule;
import com.smarthome.d02.model.EnvironmentCondition;
import com.smarthome.d02.model.Room;
import com.smarthome.d02.model.SmartDevice;
import com.smarthome.d02.repository.RoomRepository;
import com.smarthome.d02.repository.SmartDeviceRepository;
import com.smarthome.d02.service.AutomationService;
import com.smarthome.d02.service.SensorSimulationService;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * Controller halaman simulasi sensor lingkungan per ruangan (KF-05).
 */
@Controller
@RequestMapping("/sensors")
public class SensorSimulationController {

    private final SensorSimulationService sensorSimulationService;
    private final AutomationService automationService;
    private final RoomRepository roomRepository;
    private final SmartDeviceRepository smartDeviceRepository;

    public SensorSimulationController(
            SensorSimulationService sensorSimulationService,
            AutomationService automationService,
            RoomRepository roomRepository,
            SmartDeviceRepository smartDeviceRepository) {
        this.sensorSimulationService = sensorSimulationService;
        this.automationService = automationService;
        this.roomRepository = roomRepository;
        this.smartDeviceRepository = smartDeviceRepository;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public String sensorsPage(@RequestParam(required = false) Long roomId, Model model) {
        List<Room> rooms = roomRepository.findAll().stream()
                .sorted(Comparator.comparing(Room::getRoomName, String.CASE_INSENSITIVE_ORDER))
                .toList();

        Room selectedRoom = null;
        if (!rooms.isEmpty()) {
            if (roomId != null) {
                selectedRoom = rooms.stream()
                        .filter(r -> r.getRoomId().equals(roomId))
                        .findFirst()
                        .orElse(rooms.get(0));
            } else {
                selectedRoom = rooms.get(0);
            }
        }

        EnvironmentCondition env = null;
        List<RoomDeviceView> roomDevices = List.of();
        List<RoomRuleView> roomRules = List.of();

        if (selectedRoom != null) {
            Long selectedId = selectedRoom.getRoomId();
            env = sensorSimulationService.getEnvironmentByRoom(selectedId);
            roomDevices = loadRoomDevices(selectedId);

            EnvironmentCondition finalEnv = env;
            roomRules = automationService.getAllRules().stream()
                    .filter(r -> r.getRoom() != null && selectedId.equals(r.getRoom().getRoomId()))
                    .map(r -> new RoomRuleView(
                            r.getRuleId(),
                            r.getRuleName(),
                            r.getCondition(),
                            r.getAction(),
                            r.isActive(),
                            r.isActive() && finalEnv != null && r.evaluate(finalEnv)
                    ))
                    .toList();
        }

        model.addAttribute("activePage", "sensors"); model.addAttribute("activeMenu", "sensors"); model.addAttribute("breadcrumb", "Simulasi sensor");
        model.addAttribute("pageTitle", "Simulasi Sensor");
        model.addAttribute("rooms", rooms);
        model.addAttribute("selectedRoom", selectedRoom);
        model.addAttribute("environment", env);
        model.addAttribute("roomDevices", roomDevices);
        model.addAttribute("roomRules", roomRules);
        model.addAttribute("energySavingActive", automationService.isEnergySavingModeActive());
        return "sensors";
    }

    @PostMapping("/simulate")
    @ResponseBody
    @Transactional
    public ResponseEntity<Map<String, Object>> simulateSensor(
            @RequestParam Long roomId,
            @RequestParam double temperature,
            @RequestParam double lightIntensity,
            @RequestParam boolean personPresent) {
        Map<String, Object> response = new LinkedHashMap<>();
        try {
            Map<Long, Boolean> previousStatuses = new LinkedHashMap<>();
            for (RoomDeviceView d : loadRoomDevices(roomId)) {
                previousStatuses.put(d.deviceId(), d.status());
            }

            EnvironmentCondition updatedEnv = sensorSimulationService.updateEnvironmentCondition(
                    roomId, temperature, lightIntensity, personPresent);

            List<RoomDeviceView> updatedDevices = loadRoomDevices(roomId);
            List<Map<String, Object>> devicePayloads = new ArrayList<>();
            List<Map<String, Object>> changedDevices = new ArrayList<>();

            for (RoomDeviceView d : updatedDevices) {
                boolean prev = Boolean.TRUE.equals(previousStatuses.get(d.deviceId()));
                boolean changed = prev != d.status();
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("deviceId", d.deviceId());
                item.put("deviceName", d.deviceName());
                item.put("deviceType", d.deviceType());
                item.put("status", d.status());
                item.put("changed", changed);
                devicePayloads.add(item);

                if (changed) {
                    changedDevices.add(item);
                }
            }

            List<Map<String, Object>> rulePayloads = new ArrayList<>();
            List<String> matchedRuleNames = new ArrayList<>();
            for (AutomationRule r : automationService.getAllRules()) {
                if (r.getRoom() != null && roomId.equals(r.getRoom().getRoomId())) {
                    boolean matched = r.isActive() && r.evaluate(updatedEnv);
                    Map<String, Object> rp = new LinkedHashMap<>();
                    rp.put("ruleId", r.getRuleId());
                    rp.put("ruleName", r.getRuleName());
                    rp.put("condition", r.getCondition());
                    rp.put("action", r.getAction());
                    rp.put("active", r.isActive());
                    rp.put("matched", matched);
                    rulePayloads.add(rp);
                    if (matched) {
                        matchedRuleNames.add(r.getRuleName());
                    }
                }
            }

            response.put("success", true);
            response.put("temperature", updatedEnv.getTemperature());
            response.put("lightIntensity", updatedEnv.getLightIntensity());
            response.put("personPresent", updatedEnv.isPersonPresent());
            response.put("dark", updatedEnv.isDark());
            response.put("energySavingActive", automationService.isEnergySavingModeActive());
            response.put("devices", devicePayloads);
            response.put("changedDevices", changedDevices);
            response.put("rules", rulePayloads);
            response.put("matchedRuleNames", matchedRuleNames);
            response.put("message", "Kondisi sensor berhasil diperbarui dan otomatisasi dievaluasi.");
            return ResponseEntity.ok(response);
        } catch (ValidationException | ResourceNotFoundException | IllegalArgumentException ex) {
            response.put("success", false);
            response.put("message", ex.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    private List<RoomDeviceView> loadRoomDevices(Long roomId) {
        return smartDeviceRepository.findAll().stream()
                .filter(d -> d.getRoom() != null && roomId.equals(d.getRoom().getRoomId()))
                .sorted(Comparator.comparing(SmartDevice::getDeviceName, String.CASE_INSENSITIVE_ORDER))
                .map(d -> new RoomDeviceView(
                        d.getDeviceId(),
                        d.getDeviceName(),
                        resolveDeviceType(d),
                        d.getStatus()
                ))
                .toList();
    }

    private String resolveDeviceType(SmartDevice device) {
        String simple = device.getClass().getSimpleName().toUpperCase(Locale.ROOT);
        if (simple.contains("AC") || simple.contains("AIR")) return "AC";
        if (simple.contains("FAN")) return "FAN";
        if (simple.contains("TV") || simple.contains("TELEVISION")) return "TV";
        return "LAMP";
    }

    public record RoomDeviceView(Long deviceId, String deviceName, String deviceType, boolean status) {
    }

    public record RoomRuleView(
            Long ruleId,
            String ruleName,
            String condition,
            String action,
            boolean active,
            boolean matchedNow) {
    }
}