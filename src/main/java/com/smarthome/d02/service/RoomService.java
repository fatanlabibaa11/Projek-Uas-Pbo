package com.smarthome.d02.service;

import com.smarthome.d02.dto.RoomFormDto;
import com.smarthome.d02.dto.RoomSummaryDto;
import com.smarthome.d02.model.Room;
import java.util.List;

/**
 * Kontrak layanan manajemen ruangan (KF-02).
 */
public interface RoomService {

    List<RoomSummaryDto> getAllRooms();

    Room getRoomById(Long roomId);

    RoomSummaryDto createRoom(RoomFormDto form);

    RoomSummaryDto updateRoom(Long roomId, RoomFormDto form);

    void deleteRoom(Long roomId);
}
