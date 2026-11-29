package com.smarthome.d02.dto;

import java.time.LocalDateTime;

/**
 * DTO ringkas untuk item riwayat aktivitas pada Dashboard dan halaman Riwayat.
 */
public record ActivityHistoryItemDto(
        Long historyId,
        String activityType,
        String sourceLabel,
        LocalDateTime activityTime,
        String description,
        String roomName,
        Long deviceId,
        String deviceName,
        String deviceType
) {
}
