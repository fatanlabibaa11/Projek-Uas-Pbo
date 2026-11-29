package com.smarthome.d02.dto;

/**
 * Payload permintaan pengaturan parameter spesifik perangkat
 * (brightness untuk Lamp, temperature untuk AC, speed untuk Fan, channel untuk TV).
 */
public class DeviceSettingsRequest {

    private Integer brightness;
    private Integer temperature;
    private Integer speed;
    private Integer channel;

    public Integer getBrightness() {
        return brightness;
    }

    public void setBrightness(Integer brightness) {
        this.brightness = brightness;
    }

    public Integer getTemperature() {
        return temperature;
    }

    public void setTemperature(Integer temperature) {
        this.temperature = temperature;
    }

    public Integer getSpeed() {
        return speed;
    }

    public void setSpeed(Integer speed) {
        this.speed = speed;
    }

    public Integer getChannel() {
        return channel;
    }

    public void setChannel(Integer channel) {
        this.channel = channel;
    }
}
