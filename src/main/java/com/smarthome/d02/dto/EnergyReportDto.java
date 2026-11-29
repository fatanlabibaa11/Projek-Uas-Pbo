package com.smarthome.d02.dto;

import java.time.LocalDateTime;
import java.util.List;

public record EnergyReportDto(
        String period,
        LocalDateTime from,
        LocalDateTime to,
        double totalEnergyKwh,
        double estimatedCost,
        double activePowerWatt,
        double tariffPerKwh,
        List<EnergyTrendPointDto> trend,
        List<DeviceEnergyContributionDto> deviceContributions
) {
}
