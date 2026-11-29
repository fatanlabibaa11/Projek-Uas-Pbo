package com.smarthome.d02.service.impl;

import com.smarthome.d02.dto.DeviceEnergyContributionDto;
import com.smarthome.d02.dto.EnergyReportDto;
import com.smarthome.d02.dto.EnergySummaryDto;
import com.smarthome.d02.dto.EnergyTrendPointDto;
import com.smarthome.d02.exception.ResourceNotFoundException;
import com.smarthome.d02.exception.ValidationException;
import com.smarthome.d02.model.ActivityHistory;
import com.smarthome.d02.model.EnergyMonitor;
import com.smarthome.d02.model.EnergySettings;
import com.smarthome.d02.model.SmartDevice;
import com.smarthome.d02.repository.ActivityHistoryRepository;
import com.smarthome.d02.repository.EnergySettingsRepository;
import com.smarthome.d02.repository.SmartDeviceRepository;
import com.smarthome.d02.service.EnergyService;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Energy reports are calculated from persisted device state/power snapshots and their durations.
 */
@Service
@Transactional(readOnly = true)
public class EnergyServiceImpl implements EnergyService {

    private static final DateTimeFormatter WEEK_LABEL_FORMAT =
            DateTimeFormatter.ofPattern("EEE d", Locale.forLanguageTag("id-ID"));

    private final SmartDeviceRepository smartDeviceRepository;
    private final ActivityHistoryRepository activityHistoryRepository;
    private final EnergySettingsRepository energySettingsRepository;
    private final double defaultTariffPerKwh;
    private final double assumedDailyHours;

    public EnergyServiceImpl(
            SmartDeviceRepository smartDeviceRepository,
            ActivityHistoryRepository activityHistoryRepository,
            EnergySettingsRepository energySettingsRepository,
            @Value("${smarthome.energy.tariff-per-kwh:1500.0}") double tariffPerKwh,
            @Value("${smarthome.energy.assumed-daily-hours:4.0}") double assumedDailyHours) {
        this.smartDeviceRepository = smartDeviceRepository;
        this.activityHistoryRepository = activityHistoryRepository;
        this.energySettingsRepository = energySettingsRepository;
        if (!Double.isFinite(tariffPerKwh) || tariffPerKwh < 0) {
            throw new IllegalArgumentException("Tarif listrik konfigurasi harus berupa angka nol atau lebih.");
        }
        if (!Double.isFinite(assumedDailyHours) || assumedDailyHours < 0) {
            throw new IllegalArgumentException("Durasi simulasi harian harus berupa angka nol atau lebih.");
        }
        this.defaultTariffPerKwh = tariffPerKwh;
        this.assumedDailyHours = assumedDailyHours;
    }

    @Override
    public EnergySummaryDto getEnergySummary() {
        List<SmartDevice> devices = smartDeviceRepository.findAllWithRoom();
        double totalActiveWatt = 0.0;
        int activeCount = 0;
        for (SmartDevice device : devices) {
            if (device.getStatus()) {
                activeCount++;
                totalActiveWatt += device.getPowerConsumption();
            }
        }

        double dailyKwh = (totalActiveWatt / 1000.0) * assumedDailyHours;
        double roundedWatt = round(totalActiveWatt, 1);
        double roundedKwh = round(dailyKwh, 3);
        EnergyMonitor monitor = new EnergyMonitor(getTariffPerKwh());
        return new EnergySummaryDto(
                roundedWatt,
                roundedKwh,
                monitor.estimateCost(roundedKwh),
                monitor.getTariffPerKwh(),
                activeCount,
                devices.size()
        );
    }

    @Override
    public double calculateDevicePower(Long deviceId) {
        SmartDevice device = smartDeviceRepository.findByIdWithRoom(deviceId)
                .orElseThrow(() -> new ResourceNotFoundException("Perangkat dengan ID " + deviceId + " tidak ditemukan."));
        return device.getPowerConsumption();
    }

    @Override
    public double getTariffPerKwh() {
        return energySettingsRepository.findById(EnergySettings.SETTINGS_ID)
                .map(EnergySettings::getTariffPerKwh)
                .orElse(defaultTariffPerKwh);
    }

    @Override
    @Transactional
    public void updateTariff(double tariffPerKwh) {
        if (!Double.isFinite(tariffPerKwh) || tariffPerKwh < 0) {
            throw new ValidationException("Tarif listrik per kWh harus berupa angka nol atau lebih.");
        }
        EnergySettings settings = energySettingsRepository.findById(EnergySettings.SETTINGS_ID)
                .orElseGet(() -> new EnergySettings(defaultTariffPerKwh));
        settings.setTariffPerKwh(tariffPerKwh);
        energySettingsRepository.save(settings);
    }

    @Override
    @Transactional
    public EnergyReportDto getEnergyReport(String period) {
        String normalizedPeriod = normalizePeriod(period);
        LocalDateTime now = LocalDateTime.now();
        LocalDate startDate = normalizedPeriod.equals("week") ? now.toLocalDate().minusDays(6) : now.toLocalDate();
        LocalDateTime from = startDate.atStartOfDay();
        LocalDateTime to = now;
        List<SmartDevice> devices = smartDeviceRepository.findAllWithRoom();
        initializeTelemetryBaselines(devices);
        List<ActivityHistory> events = activityHistoryRepository.findEnergyEventsBetween(from, now.plusNanos(1));
        Map<Long, List<ActivityHistory>> eventsByDevice = new HashMap<>();
        for (ActivityHistory event : events) {
            eventsByDevice.computeIfAbsent(event.getDeviceIdSnapshot(), ignored -> new ArrayList<>()).add(event);
        }

        int bucketCount = normalizedPeriod.equals("week") ? 7 : 24;
        double[] bucketKwh = new double[bucketCount];
        List<EnergyTrendPointDto> trend = new ArrayList<>(bucketCount);
        for (int i = 0; i < bucketCount; i++) {
            LocalDateTime bucketStart = normalizedPeriod.equals("week")
                    ? startDate.plusDays(i).atStartOfDay()
                    : startDate.atStartOfDay().plusHours(i);
            String label = normalizedPeriod.equals("week")
                    ? bucketStart.format(WEEK_LABEL_FORMAT)
                    : String.format(Locale.ROOT, "%02d", i);
            trend.add(new EnergyTrendPointDto(label, 0.0, 0.0));
        }

        List<DeviceEnergyContributionDto> contributions = new ArrayList<>();
        double activePowerWatt = 0.0;
        for (SmartDevice device : devices) {
            if (device.getStatus()) {
                activePowerWatt += device.getPowerConsumption();
            }
            double[] deviceBuckets = calculateDeviceEnergy(
                    device.getDeviceId(), from, to, startDate, normalizedPeriod, eventsByDevice.get(device.getDeviceId()));
            double deviceKwh = 0.0;
            for (int i = 0; i < bucketCount; i++) {
                bucketKwh[i] += deviceBuckets[i];
                deviceKwh += deviceBuckets[i];
            }
            contributions.add(new DeviceEnergyContributionDto(
                    device.getDeviceId(),
                    device.getDeviceName(),
                    device.getRoom() != null ? device.getRoom().getRoomName() : "Ruangan dihapus",
                    device.getDeviceType(),
                    round(device.getPowerConsumption(), 1),
                    round(deviceKwh, 4),
                    0.0
            ));
        }

        double totalKwh = 0.0;
        double tariff = getTariffPerKwh();
        EnergyMonitor monitor = new EnergyMonitor(tariff);
        for (int i = 0; i < bucketCount; i++) {
            double kwh = round(bucketKwh[i], 4);
            totalKwh += bucketKwh[i];
            trend.set(i, new EnergyTrendPointDto(
                    trend.get(i).label(),
                    kwh,
                    monitor.estimateCost(kwh)
            ));
        }
        final double reportTotal = totalKwh;
        List<DeviceEnergyContributionDto> sortedContributions = contributions.stream()
                .map(item -> new DeviceEnergyContributionDto(
                        item.deviceId(),
                        item.deviceName(),
                        item.roomName(),
                        item.deviceType(),
                        item.currentPowerWatt(),
                        item.energyKwh(),
                        reportTotal > 0 ? round(item.energyKwh() * 100.0 / reportTotal, 1) : 0.0))
                .sorted((first, second) -> Double.compare(second.energyKwh(), first.energyKwh()))
                .toList();

        return new EnergyReportDto(
                normalizedPeriod,
                from,
                to,
                round(totalKwh, 4),
                monitor.estimateCost(totalKwh),
                round(activePowerWatt, 1),
                tariff,
                List.copyOf(trend),
                sortedContributions
        );
    }

    private void initializeTelemetryBaselines(List<SmartDevice> devices) {
        for (SmartDevice device : devices) {
            if (!activityHistoryRepository.existsByDeviceIdSnapshotAndDeviceStatusSnapshotIsNotNull(device.getDeviceId())) {
                activityHistoryRepository.save(ActivityHistory.createTelemetryBaseline(device));
            }
        }
    }

    private double[] calculateDeviceEnergy(
            Long deviceId,
            LocalDateTime from,
            LocalDateTime to,
            LocalDate startDate,
            String period,
            List<ActivityHistory> events) {
        int bucketCount = period.equals("week") ? 7 : 24;
        double[] buckets = new double[bucketCount];
        List<ActivityHistory> previousEvents = activityHistoryRepository.findLatestEnergyEventBefore(
                deviceId, from, PageRequest.of(0, 1));
        boolean on = false;
        double watt = 0.0;
        if (!previousEvents.isEmpty()) {
            ActivityHistory previous = previousEvents.get(0);
            on = Boolean.TRUE.equals(previous.getDeviceStatusSnapshot());
            watt = previous.getDevicePowerWattSnapshot() != null ? previous.getDevicePowerWattSnapshot() : 0.0;
        }

        LocalDateTime cursor = from;
        if (events != null) {
            for (ActivityHistory event : events) {
                if (!deviceId.equals(event.getDeviceIdSnapshot())) {
                    continue;
                }
                LocalDateTime eventTime = event.getActivityTime();
                addIntervalEnergy(buckets, cursor, eventTime, watt, on, startDate, period, to);
                cursor = eventTime;
                on = Boolean.TRUE.equals(event.getDeviceStatusSnapshot());
                watt = event.getDevicePowerWattSnapshot() != null ? event.getDevicePowerWattSnapshot() : 0.0;
            }
        }
        addIntervalEnergy(buckets, cursor, to, watt, on, startDate, period, to);
        return buckets;
    }

    private void addIntervalEnergy(
            double[] buckets,
            LocalDateTime intervalStart,
            LocalDateTime intervalEnd,
            double watt,
            boolean on,
            LocalDate startDate,
            String period,
            LocalDateTime reportEnd) {
        if (!on || watt <= 0 || !intervalStart.isBefore(intervalEnd)) {
            return;
        }
        LocalDateTime clippedEnd = intervalEnd.isAfter(reportEnd) ? reportEnd : intervalEnd;
        LocalDateTime cursor = intervalStart;
        while (cursor.isBefore(clippedEnd)) {
            int bucketIndex;
            LocalDateTime bucketEnd;
            if (period.equals("week")) {
                bucketIndex = (int) Duration.between(startDate.atStartOfDay(), cursor.toLocalDate().atStartOfDay()).toDays();
                bucketEnd = cursor.toLocalDate().plusDays(1).atStartOfDay();
            } else {
                bucketIndex = (int) Duration.between(startDate.atStartOfDay(), cursor.truncatedTo(java.time.temporal.ChronoUnit.HOURS)).toHours();
                bucketEnd = cursor.truncatedTo(java.time.temporal.ChronoUnit.HOURS).plusHours(1);
            }
            LocalDateTime segmentEnd = clippedEnd.isBefore(bucketEnd) ? clippedEnd : bucketEnd;
            if (bucketIndex >= 0 && bucketIndex < buckets.length) {
                double hours = Duration.between(cursor, segmentEnd).toNanos() / 3_600_000_000_000.0;
                buckets[bucketIndex] += watt * hours / 1000.0;
            }
            cursor = segmentEnd;
        }
    }

    private String normalizePeriod(String period) {
        if (period == null || period.isBlank() || "day".equalsIgnoreCase(period)) {
            return "day";
        }
        if ("week".equalsIgnoreCase(period)) {
            return "week";
        }
        throw new ValidationException("Periode monitoring harus berupa day atau week.");
    }

    private double round(double value, int scale) {
        double factor = Math.pow(10, scale);
        return Math.round(value * factor) / factor;
    }
}
