package vn.paytech.provider.gateway.service;

import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;

import lombok.extern.slf4j.Slf4j;
import vn.paytech.provider.gateway.common.JCode.PaymentCode;
import vn.paytech.provider.gateway.common.JConstants.PaymentStatus;
import vn.paytech.provider.gateway.entity.Payment;
import vn.paytech.provider.gateway.exception.RestException;
import vn.paytech.provider.gateway.exception.SaveDataException;
import vn.paytech.provider.gateway.repository.PaymentRepository;
import vn.paytech.provider.gateway.utils.Utils;

@Service
@Slf4j
public class PaymentService {
	@Autowired
	private PaymentRepository paymentRepository;
	
	public Payment save(Payment payment) {
		try {
			Payment result = paymentRepository.save(payment);
			return result;
		} catch (DataAccessException e) {
			log.error("Lỗi khi lưu dữ liệu payment: " + e.getMessage(), e);
	        throw new SaveDataException("Lỗi cập nhật trạng thái thanh toán! Vui lòng thử lại!");
		}
	}
	
	public Payment updateStatus(Payment currentPayment, PaymentStatus newStatus) {
		if(Utils.isNotEmpty(currentPayment.getId())) {
			currentPayment.setContent(currentPayment.getStatus() + " => " + newStatus.name());
		}
		Payment payment = save(currentPayment);
		return payment;
	}

	public Payment findById(String id) {
		Optional<Payment> optionalPayment = paymentRepository.findById(id);
		return optionalPayment.orElseThrow(() -> new RestException(PaymentCode.PAYMENT_NOT_FOUND.code, "Không tìm thấy giao dịch thanh toán"));
	}

	public Payment findByOrderId(String id) {
		Optional<Payment> optionalPayment = paymentRepository.findByOrderId(id);
		return optionalPayment.orElseThrow(() -> new RestException(PaymentCode.PAYMENT_NOT_FOUND.code, "Không tìm thấy giao dịch thanh toán"));
	}
}
