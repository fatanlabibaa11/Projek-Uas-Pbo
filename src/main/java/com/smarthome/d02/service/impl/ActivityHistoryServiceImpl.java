package com.smarthome.d02.service.impl;

import com.smarthome.d02.dto.ActivityHistoryItemDto;
import com.smarthome.d02.exception.ValidationException;
import com.smarthome.d02.model.ActivityHistory;
import com.smarthome.d02.model.AutomationRule;
import com.smarthome.d02.model.SmartDevice;
import com.smarthome.d02.repository.ActivityHistoryRepository;
import com.smarthome.d02.service.ActivityHistoryService;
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
        ActivityHistory history = new ActivityHistory();
        history.record(activityType, description);
        history.setRoomNameSnapshot(roomName != null && !roomName.isBlank() ? roomName.trim() : "Sistem");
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
        return activityHistoryRepository.findAllByOrderByActivityTimeDescHistoryIdDesc().stream()
                .map(this::toDto)
                .toList();
    }

    private ActivityHistoryItemDto toDto(ActivityHistory history) {
        String roomName = history.getRoomNameSnapshot() != null && !history.getRoomNameSnapshot().isBlank()
                ? history.getRoomNameSnapshot()
                : "-";
        return new ActivityHistoryItemDto(
                history.getHistoryId(),
                history.getActivityType(),
                resolveSourceLabel(history.getActivityType()),
                history.getActivityTime(),
                history.getDescription(),
                roomName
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
