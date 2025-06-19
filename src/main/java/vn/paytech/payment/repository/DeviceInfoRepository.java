package vn.paytech.payment.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import vn.paytech.payment.entity.DeviceInfo;

public interface DeviceInfoRepository extends JpaRepository<DeviceInfo, Long> {

	@Query(value = "SELECT d FROM DeviceInfo d WHERE d.deviceId = :deviceId")
	Optional<DeviceInfo> findDeviceInfo(String deviceId);
	
}
