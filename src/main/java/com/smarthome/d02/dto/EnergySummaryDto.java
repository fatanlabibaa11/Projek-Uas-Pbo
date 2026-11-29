package com.smarthome.d02.dto;

/**
 * Ringkasan konsumsi daya dan estimasi biaya listrik rumah pintar.
 */
public record EnergySummaryDto(
        double totalActiveWatt,
        double estimatedDailyKwh,
        double estimatedDailyCost,
        double tariffPerKwh,
        int activeDeviceCount,
        int totalDeviceCount
) {
}
