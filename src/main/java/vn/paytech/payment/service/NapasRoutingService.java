package vn.paytech.payment.service;

import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

import vn.paytech.payment.entity.NapasRouting;
import vn.paytech.payment.repository.NapasRoutingRepository;

@Primary
@Service
public class NapasRoutingService {

	@Autowired
	private NapasRoutingRepository napasRoutingRepository;

	public Optional<NapasRouting> findNapasRouting(String channel, String providerCode) {
		return napasRoutingRepository.findNapasRouting(channel, providerCode);
	}

}
