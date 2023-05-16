package vn.paytech.provider.gateway.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import vn.paytech.provider.gateway.entity.Payment;
import vn.paytech.provider.gateway.io.QRCodeRequest;
import vn.paytech.provider.gateway.repository.PaymentRepository;

@Service
public class PaymentService {
	@Autowired
	private PaymentRepository paymentRepository;

	public Payment create(QRCodeRequest request) {
		// TODO Auto-generated method stub
		return null;
	}
}
