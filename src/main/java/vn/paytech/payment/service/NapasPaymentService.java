package vn.paytech.payment.service;

import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import vn.paytech.payment.entity.NapasPayment;
import vn.paytech.payment.repository.NapasPaymentRepository;

@Service
public class NapasPaymentService {

	@Autowired
	private NapasPaymentRepository napasPaymentRepository;

	public Optional<NapasPayment> findById(String id) {
		return napasPaymentRepository.findById(id);
	}
	
	public NapasPayment save(NapasPayment entity) {
		return napasPaymentRepository.save(entity);
	}
	
}
