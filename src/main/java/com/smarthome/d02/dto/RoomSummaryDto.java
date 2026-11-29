package com.smarthome.d02.dto;

/**
 * Ringkasan data ruangan untuk tampilan Dashboard dan Manajemen Ruangan.
 */
public record RoomSummaryDto(
        Long roomId,
        String roomName,
        int totalDevices,
        int activeDevices,
        double temperature,
        double lightIntensity,
        boolean personPresent,
        double totalActiveWatt
) {
}
