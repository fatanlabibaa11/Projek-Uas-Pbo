package com.smarthome.d02.dto;

public record DeviceEnergyContributionDto(
        Long deviceId,
        String deviceName,
        String roomName,
        String deviceType,
        double currentPowerWatt,
        double energyKwh,
        double sharePercent
) {
}
