package com.smarthome.d02.model;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

/**
 * Perangkat Televisi pintar dengan pengaturan nomor channel (1–999).
 */
@Entity
@DiscriminatorValue("TV")
public class Television extends SmartDevice {

    public static final int MIN_CHANNEL = 1;
    public static final int MAX_CHANNEL = 999;

    @Column
    private int channel = 1;

    public Television() {
    }

    public Television(String deviceName, double powerWatt, boolean status, int channel) {
        super(deviceName, powerWatt, status);
        setChannel(channel);
    }

    public int getChannel() {
        return channel;
    }

    public void setChannel(int number) {
        if (number < MIN_CHANNEL || number > MAX_CHANNEL) {
            throw new IllegalArgumentException(
                    "Channel TV harus berada di antara " + MIN_CHANNEL + " dan " + MAX_CHANNEL + ".");
        }
        this.channel = number;
    }

    @Override
    public double getPowerConsumption() {
        return status ? powerWatt : 0.0;
    }

    @Override
    public String getDeviceType() {
        return "TV";
    }

    @Override
    public String getDeviceTypeLabel() {
        return "TV";
    }

    @Override
    public String getControlSummary() {
        return "Channel " + channel;
    }
}
