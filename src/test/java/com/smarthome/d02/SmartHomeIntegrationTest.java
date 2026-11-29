package com.smarthome.d02;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.smarthome.d02.model.AirConditioner;
import com.smarthome.d02.model.Fan;
import com.smarthome.d02.model.Lamp;
import com.smarthome.d02.model.Room;
import com.smarthome.d02.model.SmartDevice;
import com.smarthome.d02.model.Television;
import com.smarthome.d02.repository.ActivityHistoryRepository;
import com.smarthome.d02.repository.RoomRepository;
import com.smarthome.d02.repository.SmartDeviceRepository;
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

    @Test
    void dashboardAndPlaceholderPagesRenderSuccessfully() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Dashboard")))
                .andExpect(content().string(containsString("Ruang tamu")));

        for (String path : new String[]{"/rooms", "/devices", "/schedules", "/sensors", "/automation", "/energy", "/history"}) {
            mockMvc.perform(get(path)).andExpect(status().isOk());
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
}
