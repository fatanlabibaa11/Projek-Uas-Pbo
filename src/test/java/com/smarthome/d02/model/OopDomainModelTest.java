package com.smarthome.d02.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class OopDomainModelTest {

    @Test
    void encapsulationValidatesDeviceAndRoomBounds() {
        Lamp lamp = new Lamp("Lampu uji", 20.0, true, 80);
        AirConditioner ac = new AirConditioner("AC uji", 700.0, true, 24);
        Fan fan = new Fan("Kipas uji", 45.0, true, 2);
        Television tv = new Television("TV uji", 100.0, true, 5);

        assertThrows(IllegalArgumentException.class, () -> lamp.setBrightness(150));
        assertThrows(IllegalArgumentException.class, () -> ac.setTemperature(12));
        assertThrows(IllegalArgumentException.class, () -> fan.setSpeed(5));
        assertThrows(IllegalArgumentException.class, () -> tv.setChannel(0));
        assertThrows(IllegalArgumentException.class, () -> new Room(" "));
    }

    @Test
    void polymorphismComputesDifferentPowerConsumptionPerSubclass() {
        Room room = new Room("Ruang keluarga");
        Lamp lamp = new Lamp("Lampu", 20.0, true, 50); // 20 * (0.2 + 0.4) = 12.0
        AirConditioner ac = new AirConditioner("AC", 700.0, true, 22); // 700 * 1.2 = 840.0
        Fan fan = new Fan("Kipas", 60.0, true, 2); // 60 * (2/3) = 40.0
        Television tv = new Television("TV", 120.0, false, 10); // OFF -> 0.0

        room.addDevice(lamp);
        room.addDevice(ac);
        room.addDevice(fan);
        room.addDevice(tv);

        assertEquals(12.0, lamp.getPowerConsumption(), 0.01);
        assertEquals(840.0, ac.getPowerConsumption(), 0.01);
        assertEquals(40.0, fan.getPowerConsumption(), 0.01);
        assertEquals(0.0, tv.getPowerConsumption(), 0.01);
        assertEquals(892.0, room.getTotalPower(), 0.01);
        assertEquals(3, room.getActiveDevices().size());
        assertNotNull(room.getEnvironmentCondition());
    }

    @Test
    void scheduleAutomationAndEnergyMonitorBehaviorMatchUml() {
        Room room = new Room("Kamar", new EnvironmentCondition(32.0, 50.0, false));
        AirConditioner ac = new AirConditioner("AC Kamar", 700.0, false, 24);
        Lamp lamp = new Lamp("Lampu Kamar", 20.0, false, 70);
        room.addDevice(ac);
        room.addDevice(lamp);

        assertTrue(room.getEnvironmentCondition().isDark());

        AutomationRule rule = new AutomationRule(
                "AC saat panas", "TEMPERATURE > 30", "TURN_ON", room, List.of(ac));
        assertTrue(rule.evaluate(room.getEnvironmentCondition()));
        rule.runAction();
        assertTrue(ac.getStatus());

        // Jadwal lintas tengah malam 18:00 -> 06:00
        Schedule schedule = new Schedule(lamp, LocalTime.of(18, 0), LocalTime.of(6, 0));
        assertTrue(schedule.execute(LocalTime.of(22, 0)));
        assertTrue(lamp.getStatus());
        assertTrue(schedule.execute(LocalTime.of(8, 0)));
        assertFalse(lamp.getStatus());

        EnergyMonitor monitor = new EnergyMonitor(1500.0);
        assertEquals(770.0, monitor.calculateUsage(ac), 0.01);
        List<SmartDevice> turnedOff = monitor.applyEnergySaving(List.of(ac, lamp));
        assertEquals(1, turnedOff.size());
        assertFalse(ac.getStatus());
    }
}
