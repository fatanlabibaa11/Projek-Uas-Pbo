package com.smarthome.d02.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Kelas domain pemantauan energi listrik dan mode hemat energi (Dependensi ke SmartDevice).
 */
public class EnergyMonitor {

    public static final double DEFAULT_TARIFF_PER_KWH = 1500.0;

    private double tariffPerKwh;

    public EnergyMonitor() {
        this(DEFAULT_TARIFF_PER_KWH);
    }

    public EnergyMonitor(double tariffPerKwh) {
        setTariffPerKwh(tariffPerKwh);
    }

    public double getTariffPerKwh() {
        return tariffPerKwh;
    }

    public void setTariffPerKwh(double tariffPerKwh) {
        if (Double.isNaN(tariffPerKwh) || tariffPerKwh < 0) {
            throw new IllegalArgumentException("Tarif listrik per kWh tidak boleh negatif.");
        }
        this.tariffPerKwh = tariffPerKwh;
    }

    /**
     * Menghitung konsumsi daya sesaat (Watt) suatu perangkat secara polimorfik.
     */
    public double calculateUsage(SmartDevice device) {
        if (device == null) {
            return 0.0;
        }
        return device.getPowerConsumption();
    }

    /**
     * Menghitung energi terpakai (kWh) suatu perangkat dalam durasi tertentu (jam).
     */
    public double calculateUsageKwh(SmartDevice device, double durationHours) {
        if (device == null || durationHours <= 0) {
            return 0.0;
        }
        return (calculateUsage(device) / 1000.0) * durationHours;
    }

    /**
     * Memperkirakan biaya listrik (Rupiah) dari total energi kWh.
     */
    public double estimateCost(double totalKwh) {
        if (totalKwh <= 0) {
            return 0.0;
        }
        return Math.round(totalKwh * tariffPerKwh);
    }

    /**
     * Memperkirakan total biaya listrik dari daftar perangkat aktif selama durasi simulasi tertentu.
     */
    public double estimateCost(List<SmartDevice> devices, double durationHours) {
        if (devices == null || devices.isEmpty() || durationHours <= 0) {
            return 0.0;
        }
        double totalKwh = 0.0;
        for (SmartDevice device : devices) {
            totalKwh += calculateUsageKwh(device, durationHours);
        }
        return estimateCost(totalKwh);
    }

    /**
     * Menjalankan mode hemat energi: mematikan perangkat aktif yang tidak diperlukan
     * (misalnya pada ruangan kosong atau perangkat non-esensial) dan mengembalikan daftar yang dimatikan.
     */
    public List<SmartDevice> applyEnergySaving(List<SmartDevice> devices) {
        List<SmartDevice> turnedOffDevices = new ArrayList<>();
        if (devices == null) {
            return turnedOffDevices;
        }
        for (SmartDevice device : devices) {
            if (!device.getStatus()) {
                continue;
            }
            boolean roomUnoccupied = device.getRoom() != null
                    && device.getRoom().getEnvironmentCondition() != null
                    && !device.getRoom().getEnvironmentCondition().isPersonPresent();

            if (roomUnoccupied || !device.isEssentialForEnergySaving()) {
                device.turnOff();
                turnedOffDevices.add(device);
            }
        }
        return turnedOffDevices;
    }
}
