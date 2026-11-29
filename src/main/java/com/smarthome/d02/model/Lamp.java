package com.smarthome.d02.model;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

/**
 * Perangkat Lampu pintar dengan pengaturan tingkat kecerahan (0–100%).
 */
@Entity
@DiscriminatorValue("LAMP")
public class Lamp extends SmartDevice {

    public static final int MIN_BRIGHTNESS = 0;
    public static final int MAX_BRIGHTNESS = 100;

    @Column
    private int brightness = 70;

    public Lamp() {
    }

    public Lamp(String deviceName, double powerWatt, boolean status, int brightness) {
        super(deviceName, powerWatt, status);
        setBrightness(brightness);
    }

    public int getBrightness() {
        return brightness;
    }

    public void setBrightness(int level) {
        if (level < MIN_BRIGHTNESS || level > MAX_BRIGHTNESS) {
            throw new IllegalArgumentException(
                    "Kecerahan lampu harus berada di antara " + MIN_BRIGHTNESS + "% dan " + MAX_BRIGHTNESS + "%.");
        }
        this.brightness = level;
    }

    @Override
    public double getPowerConsumption() {
        if (!status) {
            return 0.0;
        }
        double factor = 0.2 + 0.8 * (brightness / 100.0);
        return Math.round(powerWatt * factor * 10.0) / 10.0;
    }

    @Override
    public String getDeviceType() {
        return "LAMP";
    }

    @Override
    public String getDeviceTypeLabel() {
        return "Lampu";
    }

    @Override
    public String getControlSummary() {
        return "Kecerahan " + brightness + "%";
    }

    @Override
    public boolean isEssentialForEnergySaving() {
        return room != null
                && room.getEnvironmentCondition() != null
                && room.getEnvironmentCondition().isPersonPresent()
                && room.getEnvironmentCondition().isDark();
    }
}
