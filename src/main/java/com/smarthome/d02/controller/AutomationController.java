package com.smarthome.d02.controller;

import com.smarthome.d02.exception.ResourceNotFoundException;
import com.smarthome.d02.exception.ValidationException;
import com.smarthome.d02.model.AutomationRule;
import com.smarthome.d02.model.Room;
import com.smarthome.d02.model.SmartDevice;
import com.smarthome.d02.repository.RoomRepository;
import com.smarthome.d02.repository.SmartDeviceRepository;
import com.smarthome.d02.service.AutomationService;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Controller halaman aturan otomatisasi berbasis kondisi sensor dan Mode Hemat Energi (KF-06).
 */
@Controller
@RequestMapping("/automation")
public class AutomationController {

    private final AutomationService automationService;
    private final RoomRepository roomRepository;
    private final SmartDeviceRepository smartDeviceRepository;

    public AutomationController(
            AutomationService automationService,
            RoomRepository roomRepository,
            SmartDeviceRepository smartDeviceRepository) {
        this.automationService = automationService;
        this.roomRepository = roomRepository;
        this.smartDeviceRepository = smartDeviceRepository;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public String automationPage(Model model) {
        List<Room> rooms = roomRepository.findAll().stream()
                .sorted(Comparator.comparing(Room::getRoomName, String.CASE_INSENSITIVE_ORDER))
                .toList();

        List<SmartDevice> allDevices = smartDeviceRepository.findAll().stream()
                .sorted(Comparator.comparing(SmartDevice::getDeviceName, String.CASE_INSENSITIVE_ORDER))
                .toList();

        List<RuleView> rules = automationService.getAllRules().stream()
                .map(this::toView)
                .toList();

        long activeRuleCount = rules.stream().filter(RuleView::active).count();

        model.addAttribute("activePage", "automation"); model.addAttribute("activeMenu", "automation"); model.addAttribute("breadcrumb", "Otomatisasi");
        model.addAttribute("pageTitle", "Otomatisasi & Hemat Energi");
        model.addAttribute("rooms", rooms);
        model.addAttribute("rules", rules);
        model.addAttribute("totalRules", rules.size());
        model.addAttribute("activeRules", activeRuleCount);
        model.addAttribute("energySavingActive", automationService.isEnergySavingModeActive());
        model.addAttribute("roomsDevicesJson", buildRoomDevicesJson(rooms, allDevices));
        return "automation";
    }

    @PostMapping("/rules")
    public String createRule(
            @RequestParam String ruleName,
            @RequestParam String condition,
            @RequestParam String action,
            @RequestParam Long roomId,
            @RequestParam(name = "targetDeviceIds", required = false) List<Long> targetDeviceIds,
            RedirectAttributes redirectAttributes) {
        try {
            automationService.createRule(ruleName, condition, action, roomId, targetDeviceIds);
            redirectAttributes.addFlashAttribute("successMessage", "Aturan otomatisasi berhasil ditambahkan.");
        } catch (ValidationException | ResourceNotFoundException | IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/automation";
    }

    @PostMapping("/rules/{id}/edit")
    public String updateRule(
            @PathVariable Long id,
            @RequestParam String ruleName,
            @RequestParam String condition,
            @RequestParam String action,
            @RequestParam Long roomId,
            @RequestParam(name = "targetDeviceIds", required = false) List<Long> targetDeviceIds,
            @RequestParam(defaultValue = "false") boolean active,
            RedirectAttributes redirectAttributes) {
        try {
            automationService.updateRule(id, ruleName, condition, action, roomId, targetDeviceIds, active);
            redirectAttributes.addFlashAttribute("successMessage", "Aturan otomatisasi berhasil diperbarui.");
        } catch (ValidationException | ResourceNotFoundException | IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/automation";
    }

    @PostMapping("/rules/{id}/toggle")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> toggleRule(
            @PathVariable Long id,
            @RequestParam boolean active) {
        Map<String, Object> body = new LinkedHashMap<>();
        try {
            AutomationRule updated = automationService.toggleRule(id, active);
            body.put("success", true);
            body.put("ruleId", updated.getRuleId());
            body.put("active", updated.isActive());
            body.put("message", updated.isActive() ? "Aturan diaktifkan." : "Aturan dinonaktifkan.");
            return ResponseEntity.ok(body);
        } catch (ValidationException | ResourceNotFoundException | IllegalArgumentException ex) {
            body.put("success", false);
            body.put("message", ex.getMessage());
            return ResponseEntity.badRequest().body(body);
        }
    }

    @PostMapping("/rules/{id}/delete")
    public String deleteRule(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            automationService.deleteRule(id);
            redirectAttributes.addFlashAttribute("successMessage", "Aturan otomatisasi berhasil dihapus.");
        } catch (ValidationException | ResourceNotFoundException | IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/automation";
    }

    @PostMapping("/energy-saving/toggle")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> toggleEnergySaving(@RequestParam boolean active) {
        Map<String, Object> body = new LinkedHashMap<>();
        try {
            automationService.setEnergySavingMode(active);
            boolean current = automationService.isEnergySavingModeActive();
            body.put("success", true);
            body.put("active", current);
            body.put("message", current
                    ? "Mode Hemat Energi aktif. Perangkat tidak diperlukan telah dimatikan."
                    : "Mode Hemat Energi dinonaktifkan.");
            return ResponseEntity.ok(body);
        } catch (RuntimeException ex) {
            body.put("success", false);
            body.put("message", ex.getMessage());
            return ResponseEntity.badRequest().body(body);
        }
    }

    @PostMapping("/energy-saving/apply")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> applyEnergySavingNow() {
        Map<String, Object> body = new LinkedHashMap<>();
        try {
            List<SmartDevice> turnedOff = automationService.applyEnergySavingNow();
            List<String> names = turnedOff.stream().map(SmartDevice::getDeviceName).toList();
            body.put("success", true);
            body.put("turnedOffCount", names.size());
            body.put("turnedOffDevices", names);
            body.put("message", names.isEmpty()
                    ? "Penghematan diterapkan: tidak ada perangkat tambahan yang perlu dimatikan."
                    : "Penghematan diterapkan: " + names.size() + " perangkat dimatikan ("
                            + String.join(", ", names) + ").");
            return ResponseEntity.ok(body);
        } catch (RuntimeException ex) {
            body.put("success", false);
            body.put("message", ex.getMessage());
            return ResponseEntity.badRequest().body(body);
        }
    }

    private RuleView toView(AutomationRule rule) {
        Room room = rule.getRoom();
        List<TargetDeviceView> targets = rule.getTargetDevices().stream()
                .map(d -> new TargetDeviceView(d.getDeviceId(), d.getDeviceName(), resolveDeviceType(d)))
                .toList();
        String targetIdsCsv = targets.stream()
                .map(t -> String.valueOf(t.deviceId()))
                .collect(Collectors.joining(","));

        return new RuleView(
                rule.getRuleId(),
                rule.getRuleName(),
                rule.getCondition(),
                formatConditionHuman(rule.getCondition()),
                rule.getAction(),
                "TURN_OFF".equalsIgnoreCase(rule.getAction()) ? "Matikan Perangkat" : "Nyalakan Perangkat",
                rule.isActive(),
                room != null ? room.getRoomId() : null,
                room != null ? room.getRoomName() : "Tanpa Ruangan",
                targets,
                targetIdsCsv
        );
    }

    private String formatConditionHuman(String condition) {
        if (condition == null || condition.isBlank()) return "-";
        String[] parts = condition.trim().toUpperCase(Locale.ROOT).split("\\s+");
        if (parts.length != 3) return condition;
        String metric = parts[0];
        String op = parts[1];
        String val = parts[2];

        return switch (metric) {
            case "TEMPERATURE", "TEMP", "SUHU" -> "Suhu ruangan " + op + " " + val + " °C";
            case "LIGHT", "LIGHT_INTENSITY", "CAHAYA" -> "Intensitas cahaya " + op + " " + val + " lx";
            case "DARK", "IS_DARK" -> ("TRUE".equals(val) ^ "!=".equals(op))
                    ? "Ruangan gelap (< 100 lx)"
                    : "Ruangan terang (≥ 100 lx)";
            case "PERSON", "PERSON_PRESENT", "ORANG" -> ("TRUE".equals(val) ^ "!=".equals(op))
                    ? "Ada orang di ruangan"
                    : "Ruangan kosong (tidak ada orang)";
            default -> condition;
        };
    }

    private String buildRoomDevicesJson(List<Room> rooms, List<SmartDevice> allDevices) {
        StringBuilder sb = new StringBuilder("{");
        for (int i = 0; i < rooms.size(); i++) {
            Room room = rooms.get(i);
            if (i > 0) sb.append(',');
            sb.append('"').append(room.getRoomId()).append("\":[");
            List<SmartDevice> roomDevices = allDevices.stream()
                    .filter(d -> d.getRoom() != null && room.getRoomId().equals(d.getRoom().getRoomId()))
                    .toList();
            for (int j = 0; j < roomDevices.size(); j++) {
                SmartDevice d = roomDevices.get(j);
                if (j > 0) sb.append(',');
                sb.append("{\"id\":").append(d.getDeviceId())
                        .append(",\"name\":\"").append(escapeJson(d.getDeviceName()))
                        .append("\",\"type\":\"").append(resolveDeviceType(d)).append("\"}");
            }
            sb.append(']');
        }
        sb.append('}');
        return sb.toString();
    }

    private String escapeJson(String value) {
        if (value == null) return "";
        return value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "");
    }

    private String resolveDeviceType(SmartDevice device) {
        String simple = device.getClass().getSimpleName().toUpperCase(Locale.ROOT);
        if (simple.contains("AC") || simple.contains("AIR")) return "AC";
        if (simple.contains("FAN")) return "FAN";
        if (simple.contains("TV") || simple.contains("TELEVISION")) return "TV";
        return "LAMP";
    }

    public record TargetDeviceView(Long deviceId, String deviceName, String deviceType) {
    }

    public record RuleView(
            Long ruleId,
            String ruleName,
            String condition,
            String conditionHuman,
            String action,
            String actionLabel,
            boolean active,
            Long roomId,
            String roomName,
            List<TargetDeviceView> targetDevices,
            String targetIdsCsv) {
    }
}