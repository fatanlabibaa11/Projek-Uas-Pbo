package com.smarthome.d02.service.impl;

import com.smarthome.d02.dto.RoomFormDto;
import com.smarthome.d02.dto.RoomSummaryDto;
import com.smarthome.d02.exception.ResourceNotFoundException;
import com.smarthome.d02.exception.ValidationException;
import com.smarthome.d02.model.ActivityHistory;
import com.smarthome.d02.model.AutomationRule;
import com.smarthome.d02.model.EnvironmentCondition;
import com.smarthome.d02.model.Room;
import com.smarthome.d02.model.SmartDevice;
import com.smarthome.d02.repository.ActivityHistoryRepository;
import com.smarthome.d02.repository.AutomationRuleRepository;
import com.smarthome.d02.repository.RoomRepository;
import com.smarthome.d02.service.ActivityHistoryService;
import com.smarthome.d02.service.RoomService;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implementasi layanan CRUD Ruangan beserta penjagaan integritas relasi komposisi dan asosiasi.
 */
@Service
@Transactional
public class RoomServiceImpl implements RoomService {

    private final RoomRepository roomRepository;
    private final AutomationRuleRepository automationRuleRepository;
    private final ActivityHistoryRepository activityHistoryRepository;
    private final ActivityHistoryService activityHistoryService;

    public RoomServiceImpl(
            RoomRepository roomRepository,
            AutomationRuleRepository automationRuleRepository,
            ActivityHistoryRepository activityHistoryRepository,
            ActivityHistoryService activityHistoryService) {
        this.roomRepository = roomRepository;
        this.automationRuleRepository = automationRuleRepository;
        this.activityHistoryRepository = activityHistoryRepository;
        this.activityHistoryService = activityHistoryService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<RoomSummaryDto> getAllRooms() {
        return roomRepository.findAllWithDetails().stream()
                .map(this::toSummaryDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Room getRoomById(Long roomId) {
        return roomRepository.findByIdWithDetails(roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Ruangan dengan ID " + roomId + " tidak ditemukan."));
    }

    @Override
    public RoomSummaryDto createRoom(RoomFormDto form) {
        String normalizedName = normalizeAndValidateName(form != null ? form.getRoomName() : null);
        if (roomRepository.existsByRoomNameIgnoreCase(normalizedName)) {
            throw new ValidationException("Nama ruangan '" + normalizedName + "' sudah terdaftar.");
        }

        Room room = new Room(normalizedName);
        Room saved = roomRepository.save(room);
        activityHistoryService.recordSystemActivity(
                "SYSTEM", "Ruangan '" + saved.getRoomName() + "' ditambahkan",
                saved.getRoomName(), saved.getRoomId());
        return toSummaryDto(saved);
    }

    @Override
    public RoomSummaryDto updateRoom(Long roomId, RoomFormDto form) {
        Room room = getRoomById(roomId);
        String oldName = room.getRoomName();
        String normalizedName = normalizeAndValidateName(form != null ? form.getRoomName() : null);

        if (roomRepository.existsByRoomNameIgnoreCaseAndRoomIdNot(normalizedName, roomId)) {
            throw new ValidationException("Nama ruangan '" + normalizedName + "' sudah digunakan ruangan lain.");
        }

        room.setRoomName(normalizedName);
        Room saved = roomRepository.save(room);

        if (!oldName.equals(saved.getRoomName())) {
            activityHistoryService.recordSystemActivity(
                    "SYSTEM",
                    "Nama ruangan '" + oldName + "' diubah menjadi '" + saved.getRoomName() + "'",
                    saved.getRoomName(),
                    saved.getRoomId());
        }
        return toSummaryDto(saved);
    }

    @Override
    public void deleteRoom(Long roomId) {
        Room room = getRoomById(roomId);
        String roomName = room.getRoomName();

        // Lepaskan asosiasi aturan otomatisasi & catatan riwayat agar tidak memicu pelanggaran FK
        // dan riwayat aktivitas historis tetap terjaga dengan roomNameSnapshot.
        List<AutomationRule> rulesInRoom = automationRuleRepository.findByRoomRoomId(roomId);
        for (AutomationRule rule : rulesInRoom) {
            rule.setRoom(null);
            rule.setActive(false);
        }

        for (SmartDevice device : room.getDevices()) {
            List<AutomationRule> rulesForDevice = automationRuleRepository.findByTargetDevicesDeviceId(device.getDeviceId());
            for (AutomationRule rule : rulesForDevice) {
                rule.removeTargetDevice(device);
            }

            List<ActivityHistory> histories = activityHistoryRepository.findByDeviceDeviceId(device.getDeviceId());
            for (ActivityHistory history : histories) {
                if (history.getRoomNameSnapshot() == null || history.getRoomNameSnapshot().isBlank()) {
                    history.setRoomNameSnapshot(roomName);
                }
                if (history.getRoomIdSnapshot() == null) {
                    history.setRoomIdSnapshot(roomId);
                }
                if (history.getDeviceIdSnapshot() == null) {
                    history.setDeviceIdSnapshot(device.getDeviceId());
                }
                if (history.getDeviceNameSnapshot() == null) {
                    history.setDeviceNameSnapshot(device.getDeviceName());
                }
                if (history.getDeviceTypeSnapshot() == null) {
                    history.setDeviceTypeSnapshot(device.getDeviceType());
                }
                history.setDevice(null);
            }
        }

        automationRuleRepository.flush();
        activityHistoryRepository.flush();
        roomRepository.delete(room);

        activityHistoryService.recordSystemActivity(
                "SYSTEM", "Ruangan '" + roomName + "' beserta perangkat di dalamnya dihapus",
                roomName, roomId);
    }

    private String normalizeAndValidateName(String rawName) {
        if (rawName == null || rawName.trim().isEmpty()) {
            throw new ValidationException("Nama ruangan tidak boleh kosong.");
        }
        String trimmed = rawName.trim();
        if (trimmed.length() < 2 || trimmed.length() > 60) {
            throw new ValidationException("Nama ruangan harus terdiri dari 2 hingga 60 karakter.");
        }
        return trimmed;
    }

    private RoomSummaryDto toSummaryDto(Room room) {
        EnvironmentCondition env = room.getEnvironmentCondition();
        double temp = env != null ? env.getTemperature() : 0.0;
        double light = env != null ? env.getLightIntensity() : 0.0;
        boolean personPresent = env != null && env.isPersonPresent();

        return new RoomSummaryDto(
                room.getRoomId(),
                room.getRoomName(),
                room.getDevices().size(),
                room.getActiveDevices().size(),
                temp,
                light,
                personPresent,
                room.getTotalPower()
        );
    }
}
