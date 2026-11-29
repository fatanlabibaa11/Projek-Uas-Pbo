package com.smarthome.d02.controller;

import com.smarthome.d02.dto.DevicePowerRequest;
import com.smarthome.d02.dto.DeviceResponseDto;
import com.smarthome.d02.dto.DeviceSettingsRequest;
import com.smarthome.d02.dto.RoomSummaryDto;
import com.smarthome.d02.service.DeviceService;
import com.smarthome.d02.service.RoomService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * Controller halaman MVC (/devices) dan REST API (/api/devices/**) untuk kontrol perangkat pintar (KF-03).
 */
@Controller
public class DeviceController {

    private final DeviceService deviceService;
    private final RoomService roomService;

    public DeviceController(DeviceService deviceService, RoomService roomService) {
        this.deviceService = deviceService;
        this.roomService = roomService;
    }

    @GetMapping("/devices")
    public String showDevicesPage(@RequestParam(required = false) Long roomId, Model model) {
        List<RoomSummaryDto> rooms = roomService.getAllRooms();
        RoomSummaryDto selectedRoom = null;
        List<DeviceResponseDto> devices = List.of();

        if (!rooms.isEmpty()) {
            selectedRoom = roomId != null
                    ? rooms.stream().filter(r -> r.roomId().equals(roomId)).findFirst().orElse(rooms.get(0))
                    : rooms.get(0);
            devices = deviceService.getDevicesByRoom(selectedRoom.roomId());
        }

        long activeCount = devices.stream().filter(DeviceResponseDto::status).count();

        model.addAttribute("rooms", rooms);
        model.addAttribute("selectedRoom", selectedRoom);
        model.addAttribute("devices", devices);
        model.addAttribute("activeCount", activeCount);
        model.addAttribute("totalCount", devices.size());
        model.addAttribute("activeMenu", "devices");
        model.addAttribute("pageTitle", "Perangkat");
        model.addAttribute("breadcrumb", "Perangkat");
        return "devices";
    }

    @GetMapping("/api/devices")
    @ResponseBody
    public ResponseEntity<List<DeviceResponseDto>> getDevicesByRoomApi(@RequestParam Long roomId) {
        return ResponseEntity.ok(deviceService.getDevicesByRoom(roomId));
    }

    @GetMapping("/api/devices/{id}")
    @ResponseBody
    public ResponseEntity<DeviceResponseDto> getDeviceByIdApi(@PathVariable Long id) {
        return ResponseEntity.ok(deviceService.getDeviceById(id));
    }

    @PostMapping("/api/devices/{id}/power")
    @ResponseBody
    public ResponseEntity<DeviceResponseDto> toggleDevicePower(
            @PathVariable Long id,
            @Valid @RequestBody DevicePowerRequest request) {
        return ResponseEntity.ok(deviceService.setDevicePower(id, Boolean.TRUE.equals(request.getStatus())));
    }

    @PatchMapping("/api/devices/{id}/settings")
    @ResponseBody
    public ResponseEntity<DeviceResponseDto> updateDeviceSettings(
            @PathVariable Long id,
            @RequestBody DeviceSettingsRequest request) {
        return ResponseEntity.ok(deviceService.updateDeviceSettings(id, request));
    }
}
