package com.smarthome.d02.dto;

public record EnergyTrendPointDto(
        String label,
        double energyKwh,
        double estimatedCost
) {
}
