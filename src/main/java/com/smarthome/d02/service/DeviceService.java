package com.smarthome.d02.service;

import com.smarthome.d02.dto.DeviceResponseDto;
import com.smarthome.d02.dto.DeviceSettingsRequest;
import java.util.List;

/**
 * Kontrak layanan kontrol perangkat pintar (KF-03).
 */
public interface DeviceService {

    List<DeviceResponseDto> getDevicesByRoom(Long roomId);

    DeviceResponseDto getDeviceById(Long deviceId);

    DeviceResponseDto setDevicePower(Long deviceId, boolean turnOn);

    DeviceResponseDto updateDeviceSettings(Long deviceId, DeviceSettingsRequest request);
}
