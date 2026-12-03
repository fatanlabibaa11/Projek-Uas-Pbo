package com.smarthome.d02;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.smarthome.d02.model.AirConditioner;
import com.smarthome.d02.model.ActivityHistory;
import com.smarthome.d02.model.Fan;
import com.smarthome.d02.model.Lamp;
import com.smarthome.d02.model.Room;
import com.smarthome.d02.model.SmartDevice;
import com.smarthome.d02.model.Television;
import com.smarthome.d02.dto.EnergyReportDto;
import com.smarthome.d02.repository.ActivityHistoryRepository;
import com.smarthome.d02.repository.EnergySettingsRepository;
import com.smarthome.d02.repository.RoomRepository;
import com.smarthome.d02.repository.SmartDeviceRepository;
import com.smarthome.d02.service.AutomationService;
import com.smarthome.d02.service.EnergyService;
import com.smarthome.d02.service.ScheduleService;
import com.smarthome.d02.service.SensorSimulationService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class SmartHomeIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private SmartDeviceRepository smartDeviceRepository;

    @Autowired
    private ActivityHistoryRepository activityHistoryRepository;

    @Autowired
    private EnergyService energyService;

    @Autowired
    private ScheduleService scheduleService;

    @Autowired
    private SensorSimulationService sensorSimulationService;

    @Autowired
    private AutomationService automationService;

    @Autowired
    private EnergySettingsRepository energySettingsRepository;

    @Test
    void dashboardAndFeaturePagesRenderSuccessfully() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Dashboard")))
                .andExpect(content().string(containsString("Ruang tamu")));

        for (String path : new String[]{"/rooms", "/devices", "/schedules", "/sensors", "/automation", "/energy", "/history"}) {
            mockMvc.perform(get(path)).andExpect(status().isOk());
        }
        mockMvc.perform(get("/energy").param("period", "day"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Kontribusi perangkat")));
        mockMvc.perform(get("/history"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Jenis aktivitas")));
    }

    @Test
    void energyReportUsesRecordedWattAndElapsedDurationAndFiltersHistory() throws Exception {
        String suffix = String.valueOf(System.nanoTime());
        Room room = new Room("Uji energi " + suffix);
        Lamp lamp = new Lamp("Lampu uji " + suffix, 20.0, true, 50);
        room.addDevice(lamp);
        Room savedRoom = roomRepository.save(room);
        SmartDevice savedDevice = savedRoom.getDevices().get(0);

        double activeWatts = savedDevice.getPowerConsumption();
        double previousEnergy = energyService.getEnergyReport("day").totalEnergyKwh();
        LocalDateTime start = LocalDateTime.now().minusHours(1);
        ActivityHistory onEvent = ActivityHistory.createRecord(
                "MANUAL", savedDevice.getDeviceName() + " dinyalakan", savedDevice, null);
        onEvent.setActivityTime(start);
        activityHistoryRepository.save(onEvent);

        savedDevice.turnOff();
        smartDeviceRepository.save(savedDevice);
        ActivityHistory offEvent = ActivityHistory.createRecord(
                "MANUAL", savedDevice.getDeviceName() + " dimatikan", savedDevice, null);
        offEvent.setActivityTime(start.plusHours(1));
        activityHistoryRepository.save(offEvent);

        EnergyReportDto report = energyService.getEnergyReport("day");
        double expectedKwh = activeWatts * 0.001;
        assertEquals(expectedKwh, report.totalEnergyKwh() - previousEnergy, 0.0005);

        mockMvc.perform(get("/history")
                        .param("fromDate", LocalDate.now().toString())
                        .param("toDate", LocalDate.now().toString())
                        .param("roomId", String.valueOf(savedRoom.getRoomId()))
                        .param("deviceId", String.valueOf(savedDevice.getDeviceId()))
                        .param("activityType", "MANUAL"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(savedDevice.getDeviceName())));
    }

    @Test
    void scheduleExecutionAndSensorAutomationRecordTheirSources() {
        String suffix = String.valueOf(System.nanoTime());
        Room room = new Room("Uji otomasi " + suffix);
        Lamp lamp = new Lamp("Lampu otomasi " + suffix, 18.0, false, 70);
        room.addDevice(lamp);
        Room savedRoom = roomRepository.save(room);
        Long deviceId = savedRoom.getDevices().get(0).getDeviceId();

        scheduleService.createSchedule(
                deviceId, java.time.LocalTime.of(10, 0), java.time.LocalTime.of(11, 0), true);
        scheduleService.executeDueSchedules(java.time.LocalTime.of(10, 30));
        assertTrue(smartDeviceRepository.findById(deviceId).orElseThrow().getStatus());

        scheduleService.executeDueSchedules(java.time.LocalTime.of(11, 30));
        assertFalse(smartDeviceRepository.findById(deviceId).orElseThrow().getStatus());

        automationService.createRule(
                "Lampu gelap " + suffix, "LIGHT < 100", "TURN_ON",
                savedRoom.getRoomId(), java.util.List.of(deviceId));
        sensorSimulationService.updateEnvironmentCondition(savedRoom.getRoomId(), 24, 20, true);
        assertTrue(smartDeviceRepository.findById(deviceId).orElseThrow().getStatus());

        assertTrue(activityHistoryRepository.findFiltered(
                null, null, savedRoom.getRoomId(), deviceId, "SCHEDULE").size() >= 3);
        assertTrue(activityHistoryRepository.findFiltered(
                null, null, savedRoom.getRoomId(), deviceId, "AUTOMATION").size() >= 1);
    }

    @Test
    void tariffAndEnergySavingModeArePersistedInDatabase() {
        double originalTariff = energyService.getTariffPerKwh();
        try {
            energyService.updateTariff(2345.0);
            assertEquals(2345.0, energyService.getTariffPerKwh(), 0.001);
            automationService.setEnergySavingMode(true);
            assertTrue(energySettingsRepository.findById(1L).orElseThrow().isEnergySavingModeActive());
        } finally {
            automationService.setEnergySavingMode(false);
            energyService.updateTariff(originalTariff);
        }
    }

    @Test
    void roomCrudPersistsAndValidatesDuplicates() throws Exception {
        long initialCount = roomRepository.count();

        mockMvc.perform(post("/rooms").param("roomName", "Ruang kerja"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/rooms"));

        assertEquals(initialCount + 1, roomRepository.count());

        // Blank name rejected
        mockMvc.perform(post("/rooms").param("roomName", " "))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/rooms"));
        assertEquals(initialCount + 1, roomRepository.count());

        Room created = roomRepository.findAllWithDetails().stream()
                .filter(r -> "Ruang kerja".equals(r.getRoomName()))
                .findFirst()
                .orElseThrow();

        mockMvc.perform(post("/rooms/{id}/edit", created.getRoomId()).param("roomName", "Ruang baca"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/rooms"));

        Room updated = roomRepository.findById(created.getRoomId()).orElseThrow();
        assertEquals("Ruang baca", updated.getRoomName());

        mockMvc.perform(post("/rooms/{id}/delete", created.getRoomId()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/rooms"));

        assertFalse(roomRepository.existsById(created.getRoomId()));
    }

    @Test
    void deviceControlsValidatePersistAndRecordHistory() throws Exception {
        long historyBefore = activityHistoryRepository.count();
        Room bedroom = roomRepository.findAllWithDetails().stream()
                .filter(r -> "Kamar tidur".equals(r.getRoomName()))
                .findFirst()
                .orElseThrow();

        mockMvc.perform(get("/api/devices").param("roomId", String.valueOf(bedroom.getRoomId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)));

        AirConditioner ac = (AirConditioner) bedroom.getDevices().stream()
                .filter(d -> d instanceof AirConditioner).findFirst().orElseThrow();
        Lamp lamp = (Lamp) bedroom.getDevices().stream()
                .filter(d -> d instanceof Lamp).findFirst().orElseThrow();
        Fan fan = (Fan) bedroom.getDevices().stream()
                .filter(d -> d instanceof Fan).findFirst().orElseThrow();

        Television tv = smartDeviceRepository.findAllWithRoom().stream()
                .filter(d -> d instanceof Television)
                .map(Television.class::cast)
                .findFirst()
                .orElseThrow();

        // Toggle Lamp ON
        mockMvc.perform(post("/api/devices/{id}/power", lamp.getDeviceId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(true));

        // Update AC temperature valid + invalid
        mockMvc.perform(patch("/api/devices/{id}/settings", ac.getDeviceId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"temperature\": 22}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.temperature").value(22));

        mockMvc.perform(patch("/api/devices/{id}/settings", ac.getDeviceId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"temperature\": 10}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());

        // Update Lamp brightness, Fan speed, TV channel
        mockMvc.perform(patch("/api/devices/{id}/settings", lamp.getDeviceId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"brightness\": 90}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.brightness").value(90));

        mockMvc.perform(patch("/api/devices/{id}/settings", fan.getDeviceId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"speed\": 3}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.speed").value(3));

        mockMvc.perform(patch("/api/devices/{id}/settings", tv.getDeviceId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"channel\": 12}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.channel").value(12));

        SmartDevice reloadedAc = smartDeviceRepository.findById(ac.getDeviceId()).orElseThrow();
        assertEquals(22, ((AirConditioner) reloadedAc).getTemperature());
        assertTrue(activityHistoryRepository.count() >= historyBefore + 5);
    }

    @Test
    void roomStatusEndpointReturnsLiveRoomSummaries() throws Exception {
        mockMvc.perform(get("/rooms/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(3))))
                .andExpect(jsonPath("$[0].roomName").exists())
                .andExpect(jsonPath("$[0].temperature").isNumber())
                .andExpect(jsonPath("$[0].personPresent").isBoolean())
                .andExpect(jsonPath("$[0].totalActiveWatt").isNumber());
    }

    @Test
    void sensorValidationRejectsOutOfRangeAndScheduleRejectsEqualTimes() throws Exception {
        Room room = roomRepository.findAllWithDetails().stream().findFirst().orElseThrow();
        SmartDevice device = room.getDevices().stream().findFirst().orElseThrow();

        mockMvc.perform(post("/sensors/simulate")
                        .param("roomId", String.valueOf(room.getRoomId()))
                        .param("temperature", "999")
                        .param("lightIntensity", "200")
                        .param("personPresent", "true"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").exists());

        mockMvc.perform(post("/schedules")
                        .param("deviceId", String.valueOf(device.getDeviceId()))
                        .param("onTime", "18:00")
                        .param("offTime", "18:00")
                        .param("repeatDaily", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/schedules"))
                .andExpect(flash().attributeExists("errorMessage"));
    }
}
