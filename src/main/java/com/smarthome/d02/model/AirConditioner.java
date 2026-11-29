package com.smarthome.d02.model;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

/**
 * Perangkat Air Conditioner (AC) dengan pengaturan suhu target (16–30 °C).
 */
@Entity
@DiscriminatorValue("AC")
public class AirConditioner extends SmartDevice {

    public static final int MIN_TEMPERATURE = 16;
    public static final int MAX_TEMPERATURE = 30;

    @Column
    private int temperature = 24;

    public AirConditioner() {
    }

    public AirConditioner(String deviceName, double powerWatt, boolean status, int temperature) {
        super(deviceName, powerWatt, status);
        setTemperature(temperature);
    }

    public int getTemperature() {
        return temperature;
    }

    public void setTemperature(int value) {
        if (value < MIN_TEMPERATURE || value > MAX_TEMPERATURE) {
            throw new IllegalArgumentException(
                    "Suhu AC harus berada di antara " + MIN_TEMPERATURE + " °C dan " + MAX_TEMPERATURE + " °C.");
        }
        this.temperature = value;
    }

    @Override
    public double getPowerConsumption() {
        if (!status) {
            return 0.0;
        }
        double loadMultiplier = 1.0 + Math.max(0, (26 - temperature) * 0.05);
        return Math.round(powerWatt * loadMultiplier * 10.0) / 10.0;
    }

    @Override
    public String getDeviceType() {
        return "AC";
    }

    @Override
    public String getDeviceTypeLabel() {
        return "AC";
    }

    @Override
    public String getControlSummary() {
        return "Suhu " + temperature + " °C";
    }
}
