package com.smarthome.d02.model;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

/**
 * Perangkat Kipas angin dengan pengaturan level kecepatan (1–3).
 */
@Entity
@DiscriminatorValue("FAN")
public class Fan extends SmartDevice {

    public static final int MIN_SPEED = 1;
    public static final int MAX_SPEED = 3;

    @Column
    private int speed = 1;

    public Fan() {
    }

    public Fan(String deviceName, double powerWatt, boolean status, int speed) {
        super(deviceName, powerWatt, status);
        setSpeed(speed);
    }

    public int getSpeed() {
        return speed;
    }

    public void setSpeed(int level) {
        if (level < MIN_SPEED || level > MAX_SPEED) {
            throw new IllegalArgumentException(
                    "Kecepatan kipas harus berada pada Level " + MIN_SPEED + " hingga Level " + MAX_SPEED + ".");
        }
        this.speed = level;
    }

    @Override
    public double getPowerConsumption() {
        if (!status) {
            return 0.0;
        }
        return Math.round(powerWatt * (speed / 3.0) * 10.0) / 10.0;
    }

    @Override
    public String getDeviceType() {
        return "FAN";
    }

    @Override
    public String getDeviceTypeLabel() {
        return "Kipas";
    }

    @Override
    public String getControlSummary() {
        return "Level " + speed;
    }
}
