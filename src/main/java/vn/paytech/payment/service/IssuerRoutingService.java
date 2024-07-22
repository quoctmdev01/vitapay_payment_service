package vn.paytech.payment.service;

import java.util.Optional;

import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import vn.paytech.payment.common.JConstants.Status;
import vn.paytech.payment.repository.IssuerRoutingRepository;

@Service
@RequiredArgsConstructor
public class IssuerRoutingService {

	protected final IssuerRoutingRepository repository;

	public Optional<String> findIssuerRouter(String code, String providerCode, String channel, Status status) {
		return repository.findIssuerRouter(code, providerCode, channel, status.name());
	}

}
