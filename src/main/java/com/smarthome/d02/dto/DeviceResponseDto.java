package com.smarthome.d02.dto;

import com.smarthome.d02.model.AirConditioner;
import com.smarthome.d02.model.Fan;
import com.smarthome.d02.model.Lamp;
import com.smarthome.d02.model.SmartDevice;
import com.smarthome.d02.model.Television;
import org.hibernate.Hibernate;

/**
 * DTO respons perangkat pintar untuk tampilan UI dan REST API.
 */
public record DeviceResponseDto(
        Long deviceId,
        String deviceName,
        String deviceType,
        String deviceTypeLabel,
        boolean status,
        double powerWatt,
        double currentPowerConsumption,
        String controlSummary,
        Long roomId,
        String roomName,
        Integer brightness,
        Integer temperature,
        Integer speed,
        Integer channel
) {
    public static DeviceResponseDto fromEntity(SmartDevice rawDevice) {
        SmartDevice device = (SmartDevice) Hibernate.unproxy(rawDevice);
        Integer brightness = null;
        Integer temperature = null;
        Integer speed = null;
        Integer channel = null;

        if (device instanceof Lamp lamp) {
            brightness = lamp.getBrightness();
        } else if (device instanceof AirConditioner ac) {
            temperature = ac.getTemperature();
        } else if (device instanceof Fan fan) {
            speed = fan.getSpeed();
        } else if (device instanceof Television tv) {
            channel = tv.getChannel();
        }

        Long roomId = device.getRoom() != null ? device.getRoom().getRoomId() : null;
        String roomName = device.getRoom() != null ? device.getRoom().getRoomName() : "-";

        return new DeviceResponseDto(
                device.getDeviceId(),
                device.getDeviceName(),
                device.getDeviceType(),
                device.getDeviceTypeLabel(),
                device.getStatus(),
                device.getPowerWatt(),
                device.getPowerConsumption(),
                device.getControlSummary(),
                roomId,
                roomName,
                brightness,
                temperature,
                speed,
                channel
        );
    }
}
