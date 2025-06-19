package vn.paytech.payment.service;

import java.util.Optional;

import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import vn.paytech.payment.entity.DeviceInfo;
import vn.paytech.payment.repository.DeviceInfoRepository;

@Service
@RequiredArgsConstructor
public class DeviceInfoService {

	protected final DeviceInfoRepository deviceInfoRepository;

	public Optional<DeviceInfo> findById(Long id) {
		return deviceInfoRepository.findById(id);
	}

	public Optional<DeviceInfo> findDevice(String deviceId) {
		return deviceInfoRepository.findDeviceInfo(deviceId);
	}

}
