package com.smarthome.d02.controller;

import com.smarthome.d02.exception.ResourceNotFoundException;
import com.smarthome.d02.exception.ValidationException;
import com.smarthome.d02.model.Room;
import com.smarthome.d02.model.Schedule;
import com.smarthome.d02.model.SmartDevice;
import com.smarthome.d02.repository.RoomRepository;
import com.smarthome.d02.repository.SmartDeviceRepository;
import com.smarthome.d02.service.ScheduleService;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Controller halaman manajemen jadwal otomatis perangkat pintar (KF-04).
 */
@Controller
@RequestMapping("/schedules")
public class ScheduleController {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private final ScheduleService scheduleService;
    private final RoomRepository roomRepository;
    private final SmartDeviceRepository smartDeviceRepository;

    public ScheduleController(
            ScheduleService scheduleService,
            RoomRepository roomRepository,
            SmartDeviceRepository smartDeviceRepository) {
        this.scheduleService = scheduleService;
        this.roomRepository = roomRepository;
        this.smartDeviceRepository = smartDeviceRepository;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public String schedulesPage(Model model) {
        List<Room> rooms = roomRepository.findAll().stream()
                .sorted(Comparator.comparing(Room::getRoomName, String.CASE_INSENSITIVE_ORDER))
                .toList();

        List<DeviceOptionView> devices = smartDeviceRepository.findAll().stream()
                .sorted(Comparator.comparing(
                        (SmartDevice d) -> d.getRoom() != null ? d.getRoom().getRoomName() : "",
                        String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(SmartDevice::getDeviceName, String.CASE_INSENSITIVE_ORDER))
                .map(d -> new DeviceOptionView(
                        d.getDeviceId(),
                        d.getDeviceName(),
                        resolveDeviceType(d),
                        d.getRoom() != null ? d.getRoom().getRoomId() : null,
                        d.getRoom() != null ? d.getRoom().getRoomName() : "Tanpa Ruangan"
                ))
                .toList();

        List<ScheduleView> schedules = scheduleService.getAllSchedules().stream()
                .map(this::toView)
                .toList();

        long activeCount = schedules.stream().filter(ScheduleView::active).count();
        long repeatCount = schedules.stream().filter(ScheduleView::repeatDaily).count();

        model.addAttribute("activePage", "schedules"); model.addAttribute("activeMenu", "schedules"); model.addAttribute("breadcrumb", "Jadwal");
        model.addAttribute("pageTitle", "Jadwal Perangkat");
        model.addAttribute("rooms", rooms);
        model.addAttribute("devices", devices);
        model.addAttribute("schedules", schedules);
        model.addAttribute("totalSchedules", schedules.size());
        model.addAttribute("activeSchedules", activeCount);
        model.addAttribute("repeatSchedules", repeatCount);
        model.addAttribute("defaultSimTime", LocalTime.now().format(TIME_FMT));
        return "schedules";
    }

    @PostMapping
    public String createSchedule(
            @RequestParam Long deviceId,
            @RequestParam String onTime,
            @RequestParam String offTime,
            @RequestParam(defaultValue = "false") boolean repeatDaily,
            RedirectAttributes redirectAttributes) {
        try {
            LocalTime parsedOn = parseTime(onTime, "Waktu menyala");
            LocalTime parsedOff = parseTime(offTime, "Waktu mati");
            scheduleService.createSchedule(deviceId, parsedOn, parsedOff, repeatDaily);
            redirectAttributes.addFlashAttribute("successMessage", "Jadwal perangkat berhasil ditambahkan.");
        } catch (ValidationException | ResourceNotFoundException | IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/schedules";
    }

    @PostMapping("/{id}/edit")
    public String updateSchedule(
            @PathVariable Long id,
            @RequestParam Long deviceId,
            @RequestParam String onTime,
            @RequestParam String offTime,
            @RequestParam(defaultValue = "false") boolean active,
            @RequestParam(defaultValue = "false") boolean repeatDaily,
            RedirectAttributes redirectAttributes) {
        try {
            LocalTime parsedOn = parseTime(onTime, "Waktu menyala");
            LocalTime parsedOff = parseTime(offTime, "Waktu mati");
            scheduleService.updateSchedule(id, deviceId, parsedOn, parsedOff, active, repeatDaily);
            redirectAttributes.addFlashAttribute("successMessage", "Jadwal perangkat berhasil diperbarui.");
        } catch (ValidationException | ResourceNotFoundException | IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/schedules";
    }

    @PostMapping("/{id}/toggle")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> toggleSchedule(
            @PathVariable Long id,
            @RequestParam boolean active) {
        Map<String, Object> body = new LinkedHashMap<>();
        try {
            Schedule updated = scheduleService.toggleSchedule(id, active);
            body.put("success", true);
            body.put("scheduleId", updated.getScheduleId());
            body.put("active", updated.isActive());
            body.put("message", updated.isActive() ? "Jadwal diaktifkan." : "Jadwal dinonaktifkan.");
            return ResponseEntity.ok(body);
        } catch (ValidationException | ResourceNotFoundException | IllegalArgumentException ex) {
            body.put("success", false);
            body.put("message", ex.getMessage());
            return ResponseEntity.badRequest().body(body);
        }
    }

    @PostMapping("/{id}/delete")
    public String deleteSchedule(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            scheduleService.deleteSchedule(id);
            redirectAttributes.addFlashAttribute("successMessage", "Jadwal perangkat berhasil dihapus.");
        } catch (ValidationException | ResourceNotFoundException | IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/schedules";
    }

    @PostMapping("/execute")
    public String executeSchedulesAtTime(
            @RequestParam(required = false) String simTime,
            RedirectAttributes redirectAttributes) {
        try {
            LocalTime targetTime = (simTime == null || simTime.isBlank())
                    ? LocalTime.now().withSecond(0).withNano(0)
                    : parseTime(simTime, "Waktu simulasi");
            int affected = scheduleService.executeDueSchedules(targetTime);
            String formatted = targetTime.format(TIME_FMT);
            if (affected > 0) {
                redirectAttributes.addFlashAttribute(
                        "successMessage",
                        "Evaluasi jadwal pukul " + formatted + " selesai: " + affected
                                + " perangkat berubah status secara otomatis.");
            } else {
                redirectAttributes.addFlashAttribute(
                        "successMessage",
                        "Evaluasi jadwal pukul " + formatted
                                + " selesai: seluruh perangkat sudah sesuai jadwal (0 perubahan).");
            }
        } catch (ValidationException | IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/schedules";
    }

    private LocalTime parseTime(String raw, String fieldLabel) {
        if (raw == null || raw.isBlank()) {
            throw new ValidationException(fieldLabel + " wajib diisi.");
        }
        try {
            return LocalTime.parse(raw.trim());
        } catch (DateTimeParseException ex) {
            throw new ValidationException("Format " + fieldLabel.toLowerCase(Locale.ROOT) + " tidak valid (HH:mm).");
        }
    }

    private ScheduleView toView(Schedule schedule) {
        SmartDevice device = schedule.getDevice();
        Room room = device != null ? device.getRoom() : null;
        boolean overnight = schedule.getOnTime() != null
                && schedule.getOffTime() != null
                && schedule.getOnTime().isAfter(schedule.getOffTime());
        return new ScheduleView(
                schedule.getScheduleId(),
                device != null ? device.getDeviceId() : null,
                device != null ? device.getDeviceName() : "Perangkat tidak ditemukan",
                device != null ? resolveDeviceType(device) : "LAMP",
                device != null && device.getStatus(),
                room != null ? room.getRoomId() : null,
                room != null ? room.getRoomName() : "Tanpa Ruangan",
                schedule.getOnTime() != null ? schedule.getOnTime().format(TIME_FMT) : "--:--",
                schedule.getOffTime() != null ? schedule.getOffTime().format(TIME_FMT) : "--:--",
                schedule.isActive(),
                schedule.isRepeatDaily(),
                overnight
        );
    }

    private String resolveDeviceType(SmartDevice device) {
        String simple = device.getClass().getSimpleName().toUpperCase(Locale.ROOT);
        if (simple.contains("AC") || simple.contains("AIR")) return "AC";
        if (simple.contains("FAN")) return "FAN";
        if (simple.contains("TV") || simple.contains("TELEVISION")) return "TV";
        return "LAMP";
    }

    public record DeviceOptionView(
            Long deviceId,
            String deviceName,
            String deviceType,
            Long roomId,
            String roomName) {
    }

    public record ScheduleView(
            Long scheduleId,
            Long deviceId,
            String deviceName,
            String deviceType,
            boolean deviceCurrentlyOn,
            Long roomId,
            String roomName,
            String onTime,
            String offTime,
            boolean active,
            boolean repeatDaily,
            boolean overnight) {
    }
}