package com.smarthome.d02.service.impl;

import com.smarthome.d02.dto.ActivityHistoryItemDto;
import com.smarthome.d02.dto.DashboardSummaryDto;
import com.smarthome.d02.dto.EnergySummaryDto;
import com.smarthome.d02.dto.EnergyReportDto;
import com.smarthome.d02.dto.RoomSummaryDto;
import com.smarthome.d02.service.ActivityHistoryService;
import com.smarthome.d02.service.DashboardService;
import com.smarthome.d02.service.EnergyService;
import com.smarthome.d02.service.RoomService;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implementasi layanan agregasi Dashboard utama SmartHome Hub D02.
 */
@Service
@Transactional(readOnly = true)
public class DashboardServiceImpl implements DashboardService {

    private final RoomService roomService;
    private final EnergyService energyService;
    private final ActivityHistoryService activityHistoryService;

    public DashboardServiceImpl(
            RoomService roomService,
            EnergyService energyService,
            ActivityHistoryService activityHistoryService) {
        this.roomService = roomService;
        this.energyService = energyService;
        this.activityHistoryService = activityHistoryService;
    }

    @Override
    public DashboardSummaryDto getDashboardSummary() {
        List<RoomSummaryDto> rooms = roomService.getAllRooms();
        EnergySummaryDto energySummary = energyService.getEnergySummary();
        EnergyReportDto energyReport = energyService.getEnergyReport("day");
        List<ActivityHistoryItemDto> recentActivities = activityHistoryService.getRecentActivities(5);

        int totalDevices = rooms.stream().mapToInt(RoomSummaryDto::totalDevices).sum();
        int activeDevices = rooms.stream().mapToInt(RoomSummaryDto::activeDevices).sum();

        // Jangan tampilkan suhu rata-rata palsu apabila belum terdapat ruangan (sesuai spesifikasi UI/UX)
        Double averageTemperature = null;
        if (!rooms.isEmpty()) {
            double avg = rooms.stream()
                    .mapToDouble(RoomSummaryDto::temperature)
                    .average()
                    .orElse(0.0);
            averageTemperature = Math.round(avg * 10.0) / 10.0;
        }

        return new DashboardSummaryDto(
                rooms.size(),
                totalDevices,
                activeDevices,
                averageTemperature,
                energySummary,
                energyReport,
                rooms,
                recentActivities
        );
    }
}
