package com.smarthome.d02.service.impl;

import com.smarthome.d02.exception.ResourceNotFoundException;
import com.smarthome.d02.exception.ValidationException;
import com.smarthome.d02.model.EnvironmentCondition;
import com.smarthome.d02.model.Room;
import com.smarthome.d02.repository.EnvironmentConditionRepository;
import com.smarthome.d02.repository.RoomRepository;
import com.smarthome.d02.service.AutomationService;
import com.smarthome.d02.service.SensorSimulationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implementasi layanan simulasi sensor lingkungan per ruangan (KF-05).
 * Setiap pembaruan nilai sensor langsung memicu evaluasi Automation Engine pada ruangan terkait.
 */
@Service
@Transactional
public class SensorSimulationServiceImpl implements SensorSimulationService {

    private final RoomRepository roomRepository;
    private final EnvironmentConditionRepository environmentConditionRepository;
    private final AutomationService automationService;

    public SensorSimulationServiceImpl(
            RoomRepository roomRepository,
            EnvironmentConditionRepository environmentConditionRepository,
            AutomationService automationService) {
        this.roomRepository = roomRepository;
        this.environmentConditionRepository = environmentConditionRepository;
        this.automationService = automationService;
    }

    @Override
    @Transactional(readOnly = true)
    public EnvironmentCondition getEnvironmentByRoom(Long roomId) {
        Room room = findRoomOrThrow(roomId);
        return room.getEnvironmentCondition();
    }

    @Override
    public EnvironmentCondition updateEnvironmentCondition(
            Long roomId, double temperature, double lightIntensity, boolean personPresent) {
        Room room = findRoomOrThrow(roomId);
        EnvironmentCondition env = room.getEnvironmentCondition();
        if (env == null) {
            throw new ResourceNotFoundException("Data sensor untuk ruangan " + room.getRoomName() + " tidak ditemukan.");
        }

        try {
            env.setTemperature(temperature);
            env.setLightIntensity(lightIntensity);
            env.setPersonPresent(personPresent);
        } catch (IllegalArgumentException ex) {
            throw new ValidationException(ex.getMessage());
        }

        EnvironmentCondition saved = environmentConditionRepository.save(env);

        // Langsung evaluasi aturan otomatisasi dan mode hemat energi untuk ruangan ini
        automationService.evaluateRulesForRoom(roomId);

        return saved;
    }

    private Room findRoomOrThrow(Long roomId) {
        if (roomId == null) {
            throw new ValidationException("ID ruangan tidak boleh kosong.");
        }
        return roomRepository.findById(roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Ruangan dengan ID " + roomId + " tidak ditemukan."));
    }
}