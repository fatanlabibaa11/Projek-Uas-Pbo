package com.smarthome.d02.config;

import com.smarthome.d02.model.ActivityHistory;
import com.smarthome.d02.model.AirConditioner;
import com.smarthome.d02.model.EnvironmentCondition;
import com.smarthome.d02.model.Fan;
import com.smarthome.d02.model.Lamp;
import com.smarthome.d02.model.Room;
import com.smarthome.d02.model.Television;
import com.smarthome.d02.repository.ActivityHistoryRepository;
import com.smarthome.d02.repository.RoomRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Mengisi data awal simulasi rumah pintar saat database masih kosong.
 * Jika data ruangan sudah ada di database H2, seeder tidak menimpa perubahan pengguna.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private final RoomRepository roomRepository;
    private final ActivityHistoryRepository activityHistoryRepository;

    public DataSeeder(RoomRepository roomRepository, ActivityHistoryRepository activityHistoryRepository) {
        this.roomRepository = roomRepository;
        this.activityHistoryRepository = activityHistoryRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (roomRepository.count() > 0) {
            return;
        }

        // 1. Ruang Tamu (30 °C, 180 lx, ada orang)
        Room livingRoom = new Room("Ruang tamu", new EnvironmentCondition(30.0, 180.0, true));
        Lamp livingLamp = new Lamp("Lampu ruang tamu", 18.0, true, 80);
        AirConditioner livingAc = new AirConditioner("AC ruang tamu", 750.0, false, 24);
        Television livingTv = new Television("TV ruang tamu", 120.0, true, 5);
        livingRoom.addDevice(livingLamp);
        livingRoom.addDevice(livingAc);
        livingRoom.addDevice(livingTv);

        // 2. Kamar Tidur (26 °C, 90 lx, ada orang)
        Room bedroom = new Room("Kamar tidur", new EnvironmentCondition(26.0, 90.0, true));
        AirConditioner bedroomAc = new AirConditioner("AC kamar tidur", 700.0, true, 24);
        Lamp bedroomLamp = new Lamp("Lampu kamar", 15.0, false, 70);
        Fan bedroomFan = new Fan("Kipas kamar", 45.0, false, 2);
        bedroom.addDevice(bedroomAc);
        bedroom.addDevice(bedroomLamp);
        bedroom.addDevice(bedroomFan);

        // 3. Dapur (28 °C, 320 lx, kosong)
        Room kitchen = new Room("Dapur", new EnvironmentCondition(28.0, 320.0, false));
        Lamp kitchenLamp = new Lamp("Lampu dapur", 14.0, true, 100);
        Fan kitchenFan = new Fan("Kipas dapur", 40.0, false, 1);
        kitchen.addDevice(kitchenLamp);
        kitchen.addDevice(kitchenFan);

        roomRepository.saveAll(List.of(livingRoom, bedroom, kitchen));

        LocalDateTime now = LocalDateTime.now();
        ActivityHistory h1 = ActivityHistory.createRecord(
                "MANUAL", "AC kamar tidur diatur ke 24 °C", bedroomAc, null);
        h1.setActivityTime(now.minusMinutes(18));

        ActivityHistory h2 = ActivityHistory.createRecord(
                "MANUAL", "Lampu ruang tamu dinyalakan", livingLamp, null);
        h2.setActivityTime(now.minusMinutes(42));

        ActivityHistory h3 = ActivityHistory.createRecord(
                "MANUAL", "TV ruang tamu diatur ke Channel 5", livingTv, null);
        h3.setActivityTime(now.minusHours(2));

        ActivityHistory kitchenLampBaseline = ActivityHistory.createRecord(
                "SYSTEM", "Pemantauan energi dimulai untuk " + kitchenLamp.getDeviceName(), kitchenLamp, null);
        kitchenLampBaseline.setActivityTime(now);

        activityHistoryRepository.saveAll(List.of(h1, h2, h3, kitchenLampBaseline));
    }
}
