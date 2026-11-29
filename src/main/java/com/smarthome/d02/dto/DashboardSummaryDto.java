package com.smarthome.d02.dto;

import java.util.List;

/**
 * DTO agregat untuk halaman Dashboard utama.
 * Catatan: averageTemperature bernilai null apabila belum ada ruangan terdaftar (tidak menampilkan suhu palsu).
 */
public record DashboardSummaryDto(
        int totalRooms,
        int totalDevices,
        int activeDevices,
        Double averageTemperature,
        EnergySummaryDto energySummary,
        EnergyReportDto energyReport,
        List<RoomSummaryDto> rooms,
        List<ActivityHistoryItemDto> recentActivities
) {
}
