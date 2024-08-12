package vn.paytech.payment.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import vn.paytech.payment.entity.DeviceInfo;

public interface DeviceInfoRepository extends JpaRepository<DeviceInfo, Long> {

}
