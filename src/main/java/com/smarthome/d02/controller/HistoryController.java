package com.smarthome.d02.controller;

import com.smarthome.d02.dto.ActivityHistoryItemDto;
import com.smarthome.d02.model.Room;
import com.smarthome.d02.model.SmartDevice;
import com.smarthome.d02.repository.RoomRepository;
import com.smarthome.d02.repository.SmartDeviceRepository;
import com.smarthome.d02.service.ActivityHistoryService;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class HistoryController {

    private final ActivityHistoryService activityHistoryService;
    private final RoomRepository roomRepository;
    private final SmartDeviceRepository smartDeviceRepository;

    public HistoryController(
            ActivityHistoryService activityHistoryService,
            RoomRepository roomRepository,
            SmartDeviceRepository smartDeviceRepository) {
        this.activityHistoryService = activityHistoryService;
        this.roomRepository = roomRepository;
        this.smartDeviceRepository = smartDeviceRepository;
    }

    @GetMapping("/history")
    public String historyPage(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(required = false) Long roomId,
            @RequestParam(required = false) Long deviceId,
            @RequestParam(required = false) String activityType,
            Model model) {
        List<ActivityHistoryItemDto> activities = activityHistoryService.findActivities(
                fromDate, toDate, roomId, deviceId, activityType);
        List<Room> rooms = roomRepository.findAll().stream()
                .sorted((a, b) -> a.getRoomName().compareToIgnoreCase(b.getRoomName()))
                .toList();
        List<SmartDevice> devices = smartDeviceRepository.findAllWithRoom().stream()
                .sorted((a, b) -> a.getDeviceName().compareToIgnoreCase(b.getDeviceName()))
                .toList();

        model.addAttribute("activities", activities);
        model.addAttribute("rooms", rooms);
        model.addAttribute("devices", devices);
        model.addAttribute("fromDate", fromDate);
        model.addAttribute("toDate", toDate);
        model.addAttribute("selectedRoomId", roomId);
        model.addAttribute("selectedDeviceId", deviceId);
        model.addAttribute("selectedActivityType", activityType);
        model.addAttribute("activeMenu", "history");
        model.addAttribute("pageTitle", "Riwayat aktivitas");
        model.addAttribute("breadcrumb", "Riwayat aktivitas");
        return "history";
    }
}
