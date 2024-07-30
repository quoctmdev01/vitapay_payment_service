package vn.paytech.payment.service;

import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import javax.annotation.PostConstruct;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import vn.paytech.payment.entity.NapasRouting;
import vn.paytech.payment.repository.NapasRoutingRepository;

@Service
public class InMemoryNapasRoutingService extends NapasRoutingService {

	@Autowired
	private NapasRoutingRepository napasRoutingRepository;

	private Map<String, NapasRouting> cachedMap;

	@PostConstruct
	public void init() {
		cachedMap = napasRoutingRepository.findAll().stream().collect(Collectors.toMap(
				r -> r.getChannel().toUpperCase() + "_" + r.getProviderCode().toUpperCase(), Function.identity()));
	}
	
	public Optional<NapasRouting> findNapasRouting(String channel, String providerCode) {
		return Optional.ofNullable(cachedMap.get(channel.toUpperCase() + "_" + providerCode.toUpperCase()));
	}

}
