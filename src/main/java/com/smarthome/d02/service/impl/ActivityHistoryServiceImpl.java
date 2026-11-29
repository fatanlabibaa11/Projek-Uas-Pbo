package com.smarthome.d02.service.impl;

import com.smarthome.d02.dto.ActivityHistoryItemDto;
import com.smarthome.d02.exception.ValidationException;
import com.smarthome.d02.model.ActivityHistory;
import com.smarthome.d02.model.AutomationRule;
import com.smarthome.d02.model.SmartDevice;
import com.smarthome.d02.repository.ActivityHistoryRepository;
import com.smarthome.d02.service.ActivityHistoryService;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implementasi layanan pencatatan riwayat aktivitas perangkat, jadwal, otomatisasi, dan hemat energi.
 */
@Service
@Transactional
public class ActivityHistoryServiceImpl implements ActivityHistoryService {

    private final ActivityHistoryRepository activityHistoryRepository;

    public ActivityHistoryServiceImpl(ActivityHistoryRepository activityHistoryRepository) {
        this.activityHistoryRepository = activityHistoryRepository;
    }

    @Override
    public ActivityHistoryItemDto recordDeviceActivity(String activityType, String description, SmartDevice device) {
        if (device == null) {
            throw new ValidationException("Perangkat tidak boleh null saat mencatat riwayat.");
        }
        ActivityHistory history = ActivityHistory.createRecord(activityType, description, device, null);
        ActivityHistory saved = activityHistoryRepository.save(history);
        return toDto(saved);
    }

    @Override
    public ActivityHistoryItemDto recordAutomationActivity(
            String description, SmartDevice device, AutomationRule rule) {
        ActivityHistory history = ActivityHistory.createRecord("AUTOMATION", description, device, rule);
        ActivityHistory saved = activityHistoryRepository.save(history);
        return toDto(saved);
    }

    @Override
    public ActivityHistoryItemDto recordSystemActivity(String activityType, String description, String roomName) {
        return recordSystemActivity(activityType, description, roomName, null);
    }

    @Override
    public ActivityHistoryItemDto recordSystemActivity(
            String activityType, String description, String roomName, Long roomId) {
        ActivityHistory history = new ActivityHistory();
        history.record(activityType, description);
        history.setRoomNameSnapshot(roomName != null && !roomName.isBlank() ? roomName.trim() : "Sistem");
        history.setRoomIdSnapshot(roomId);
        ActivityHistory saved = activityHistoryRepository.save(history);
        return toDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ActivityHistoryItemDto> getRecentActivities(int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 50));
        return activityHistoryRepository.findRecent(PageRequest.of(0, safeLimit)).stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ActivityHistoryItemDto> getAllActivities() {
        return activityHistoryRepository.findVisibleActivities().stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ActivityHistoryItemDto> findActivities(
            LocalDate fromDate, LocalDate toDate, Long roomId, Long deviceId, String activityType) {
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new ValidationException("Tanggal mulai tidak boleh melewati tanggal akhir.");
        }
        String normalizedType = null;
        if (activityType != null && !activityType.isBlank()) {
            normalizedType = activityType.trim().toUpperCase(Locale.ROOT);
            if (!List.of("MANUAL", "SCHEDULE", "AUTOMATION", "ENERGY_SAVING", "SYSTEM").contains(normalizedType)) {
                throw new ValidationException("Jenis aktivitas tidak dikenal.");
            }
        }
        return activityHistoryRepository.findFiltered(
                        fromDate != null ? fromDate.atStartOfDay() : null,
                        toDate != null ? toDate.plusDays(1).atStartOfDay() : null,
                        roomId,
                        deviceId,
                        normalizedType)
                .stream()
                .map(this::toDto)
                .toList();
    }

    private ActivityHistoryItemDto toDto(ActivityHistory history) {
        String roomName = history.getRoomNameSnapshot() != null && !history.getRoomNameSnapshot().isBlank()
                ? history.getRoomNameSnapshot()
                : "-";
        SmartDevice device = history.getDevice();
        if ("-".equals(roomName) && device != null && device.getRoom() != null) {
            roomName = device.getRoom().getRoomName();
        }
        return new ActivityHistoryItemDto(
                history.getHistoryId(),
                history.getActivityType(),
                resolveSourceLabel(history.getActivityType()),
                history.getActivityTime(),
                history.getDescription(),
                roomName,
                history.getDeviceIdSnapshot() != null
                        ? history.getDeviceIdSnapshot()
                        : device != null ? device.getDeviceId() : null,
                history.getDeviceNameSnapshot() != null
                        ? history.getDeviceNameSnapshot()
                        : device != null ? device.getDeviceName() : null,
                history.getDeviceTypeSnapshot() != null
                        ? history.getDeviceTypeSnapshot()
                        : device != null ? device.getDeviceType() : null
        );
    }

    private String resolveSourceLabel(String activityType) {
        if (activityType == null) {
            return "Sistem";
        }
        return switch (activityType.toUpperCase(Locale.ROOT)) {
            case "MANUAL" -> "Manual";
            case "SCHEDULE" -> "Jadwal";
            case "AUTOMATION" -> "Otomatisasi";
            case "ENERGY_SAVING" -> "Hemat energi";
            default -> "Sistem";
        };
    }
}
