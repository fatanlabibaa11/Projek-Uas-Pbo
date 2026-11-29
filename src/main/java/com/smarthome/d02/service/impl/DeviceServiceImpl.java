package com.smarthome.d02.service.impl;

import com.smarthome.d02.dto.DeviceResponseDto;
import com.smarthome.d02.dto.DeviceSettingsRequest;
import com.smarthome.d02.exception.ResourceNotFoundException;
import com.smarthome.d02.exception.ValidationException;
import com.smarthome.d02.model.AirConditioner;
import com.smarthome.d02.model.Fan;
import com.smarthome.d02.model.Lamp;
import com.smarthome.d02.model.SmartDevice;
import com.smarthome.d02.model.Television;
import com.smarthome.d02.repository.RoomRepository;
import com.smarthome.d02.repository.SmartDeviceRepository;
import com.smarthome.d02.service.ActivityHistoryService;
import com.smarthome.d02.service.DeviceService;
import java.util.List;
import org.hibernate.Hibernate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implementasi layanan kontrol perangkat pintar (ON/OFF dan pengaturan parameter per tipe perangkat).
 */
@Service
@Transactional
public class DeviceServiceImpl implements DeviceService {

    private final SmartDeviceRepository smartDeviceRepository;
    private final RoomRepository roomRepository;
    private final ActivityHistoryService activityHistoryService;

    public DeviceServiceImpl(
            SmartDeviceRepository smartDeviceRepository,
            RoomRepository roomRepository,
            ActivityHistoryService activityHistoryService) {
        this.smartDeviceRepository = smartDeviceRepository;
        this.roomRepository = roomRepository;
        this.activityHistoryService = activityHistoryService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeviceResponseDto> getDevicesByRoom(Long roomId) {
        if (!roomRepository.existsById(roomId)) {
            throw new ResourceNotFoundException("Ruangan dengan ID " + roomId + " tidak ditemukan.");
        }
        return smartDeviceRepository.findByRoomIdWithRoom(roomId).stream()
                .map(DeviceResponseDto::fromEntity)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public DeviceResponseDto getDeviceById(Long deviceId) {
        SmartDevice device = findDeviceOrThrow(deviceId);
        return DeviceResponseDto.fromEntity(device);
    }

    @Override
    public DeviceResponseDto setDevicePower(Long deviceId, boolean turnOn) {
        SmartDevice device = findDeviceOrThrow(deviceId);
        boolean previousStatus = device.getStatus();

        if (turnOn) {
            device.turnOn();
        } else {
            device.turnOff();
        }

        SmartDevice saved = smartDeviceRepository.save(device);
        if (previousStatus != turnOn) {
            String actionText = turnOn ? "dinyalakan" : "dimatikan";
            activityHistoryService.recordDeviceActivity(
                    "MANUAL", saved.getDeviceName() + " " + actionText, saved);
        }
        return DeviceResponseDto.fromEntity(saved);
    }

    @Override
    public DeviceResponseDto updateDeviceSettings(Long deviceId, DeviceSettingsRequest request) {
        if (request == null) {
            throw new ValidationException("Data pengaturan perangkat tidak boleh kosong.");
        }

        SmartDevice device = (SmartDevice) Hibernate.unproxy(findDeviceOrThrow(deviceId));
        String historyMessage = applySettingsForType(device, request);

        SmartDevice saved = smartDeviceRepository.save(device);
        activityHistoryService.recordDeviceActivity("MANUAL", historyMessage, saved);
        return DeviceResponseDto.fromEntity(saved);
    }

    private String applySettingsForType(SmartDevice device, DeviceSettingsRequest request) {
        try {
            if (device instanceof Lamp lamp) {
                if (request.getBrightness() == null) {
                    throw new ValidationException("Nilai kecerahan lampu wajib diisi (0–100%).");
                }
                lamp.setBrightness(request.getBrightness());
                return "Kecerahan " + lamp.getDeviceName() + " diatur ke " + lamp.getBrightness() + "%";
            }
            if (device instanceof AirConditioner ac) {
                if (request.getTemperature() == null) {
                    throw new ValidationException("Nilai suhu AC wajib diisi (16–30 °C).");
                }
                ac.setTemperature(request.getTemperature());
                return "Suhu " + ac.getDeviceName() + " diatur ke " + ac.getTemperature() + " °C";
            }
            if (device instanceof Fan fan) {
                if (request.getSpeed() == null) {
                    throw new ValidationException("Level kecepatan kipas wajib diisi (1–3).");
                }
                fan.setSpeed(request.getSpeed());
                return "Kecepatan " + fan.getDeviceName() + " diatur ke Level " + fan.getSpeed();
            }
            if (device instanceof Television tv) {
                if (request.getChannel() == null) {
                    throw new ValidationException("Nomor channel TV wajib diisi (1–999).");
                }
                tv.setChannel(request.getChannel());
                return "Channel " + tv.getDeviceName() + " diatur ke Channel " + tv.getChannel();
            }
        } catch (IllegalArgumentException ex) {
            throw new ValidationException(ex.getMessage());
        }
        throw new ValidationException("Tipe perangkat tidak mendukung pengaturan parameter.");
    }

    private SmartDevice findDeviceOrThrow(Long deviceId) {
        return smartDeviceRepository.findByIdWithRoom(deviceId)
                .orElseThrow(() -> new ResourceNotFoundException("Perangkat dengan ID " + deviceId + " tidak ditemukan."));
    }
}
