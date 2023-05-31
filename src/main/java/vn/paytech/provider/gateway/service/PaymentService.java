package vn.paytech.provider.gateway.service;

import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import vn.paytech.provider.gateway.common.JConstants.PaymentStatus;
import vn.paytech.provider.gateway.entity.Payment;
import vn.paytech.provider.gateway.repository.PaymentRepository;
import vn.paytech.provider.gateway.utils.Utils;

@Service
public class PaymentService {
	@Autowired
	private PaymentRepository paymentRepository;
	
	public Payment save(Payment payment) {
		Payment result = paymentRepository.save(payment);
		return result;
	}
	
	public Payment updateStatus(Payment currentPayment, PaymentStatus newStatus) {
		if(Utils.isNotEmpty(currentPayment.getId())) {
			currentPayment.setContent(currentPayment.getStatus() + " => " + newStatus.name());
		}
		Payment payment = save(currentPayment);
		return payment;
	}

	public Optional<Payment> findById(String id) {
		return paymentRepository.findById(id);
	}
}
