package com.smarthome.d02.service.impl;

import com.smarthome.d02.dto.EnergySummaryDto;
import com.smarthome.d02.exception.ResourceNotFoundException;
import com.smarthome.d02.model.EnergyMonitor;
import com.smarthome.d02.model.SmartDevice;
import com.smarthome.d02.repository.SmartDeviceRepository;
import com.smarthome.d02.service.EnergyService;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implementasi layanan pemantauan energi listrik berbasis kelas domain EnergyMonitor.
 */
@Service
@Transactional(readOnly = true)
public class EnergyServiceImpl implements EnergyService {

    private final SmartDeviceRepository smartDeviceRepository;
    private final EnergyMonitor energyMonitor;
    private final double assumedDailyHours;

    public EnergyServiceImpl(
            SmartDeviceRepository smartDeviceRepository,
            @Value("${smarthome.energy.tariff-per-kwh:1500.0}") double tariffPerKwh,
            @Value("${smarthome.energy.assumed-daily-hours:4.0}") double assumedDailyHours) {
        this.smartDeviceRepository = smartDeviceRepository;
        this.energyMonitor = new EnergyMonitor(tariffPerKwh);
        this.assumedDailyHours = assumedDailyHours;
    }

    @Override
    public EnergySummaryDto getEnergySummary() {
        List<SmartDevice> devices = smartDeviceRepository.findAllWithRoom();
        double totalActiveWatt = 0.0;
        double totalDailyKwh = 0.0;
        int activeCount = 0;

        for (SmartDevice device : devices) {
            if (device.getStatus()) {
                activeCount++;
            }
            totalActiveWatt += energyMonitor.calculateUsage(device);
            totalDailyKwh += energyMonitor.calculateUsageKwh(device, assumedDailyHours);
        }

        double roundedWatt = Math.round(totalActiveWatt * 10.0) / 10.0;
        double roundedKwh = Math.round(totalDailyKwh * 100.0) / 100.0;
        double estimatedCost = energyMonitor.estimateCost(roundedKwh);

        return new EnergySummaryDto(
                roundedWatt,
                roundedKwh,
                estimatedCost,
                energyMonitor.getTariffPerKwh(),
                activeCount,
                devices.size()
        );
    }

    @Override
    public double calculateDevicePower(Long deviceId) {
        SmartDevice device = smartDeviceRepository.findByIdWithRoom(deviceId)
                .orElseThrow(() -> new ResourceNotFoundException("Perangkat dengan ID " + deviceId + " tidak ditemukan."));
        return energyMonitor.calculateUsage(device);
    }

    @Override
    public double getTariffPerKwh() {
        return energyMonitor.getTariffPerKwh();
    }
}
