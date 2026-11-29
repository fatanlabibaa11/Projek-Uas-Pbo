package com.smarthome.d02.repository;

import com.smarthome.d02.model.AutomationRule;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Repository JPA untuk entitas AutomationRule (kontrak data untuk modul Otomatisasi).
 */
@Repository
public interface AutomationRuleRepository extends JpaRepository<AutomationRule, Long> {

    List<AutomationRule> findByRoomRoomId(Long roomId);

    List<AutomationRule> findByTargetDevicesDeviceId(Long deviceId);

    List<AutomationRule> findByActiveTrue();
}
