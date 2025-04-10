package vn.paytech.payment.service;

import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import vn.paytech.payment.entity.PaymentMethodConfig;
import vn.paytech.payment.repository.PaymentMethodConfigRepository;

@Service
@RequiredArgsConstructor
public class PaymentMethodConfigService {

	@Autowired
	protected final PaymentMethodConfigRepository paymentMethodRepository;

	public Optional<PaymentMethodConfig> findByPaymentMethodCode(String paymentMethodCode) {
		return paymentMethodRepository.findByPaymentMethodCode(paymentMethodCode);
	}

	public List<PaymentMethodConfig> findPaymentMethodConfigs(int active) {
		return paymentMethodRepository.findPaymentMethodConfigs(active);
	}

}
