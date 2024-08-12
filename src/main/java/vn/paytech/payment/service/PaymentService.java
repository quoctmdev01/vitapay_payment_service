package vn.paytech.payment.service;

import java.util.Date;
import java.util.Optional;

import javax.transaction.Transactional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;

import lombok.extern.slf4j.Slf4j;
import vn.paytech.payment.common.JCode.PaymentCode;
import vn.paytech.payment.common.JConstants.PaymentStatus;
import vn.paytech.payment.common.JConstants.TransactionType;
import vn.paytech.payment.entity.Payment;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.exception.SaveDataException;
import vn.paytech.payment.repository.PaymentRepository;
import vn.paytech.payment.utils.Utils;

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
		if (Utils.isNotEmpty(currentPayment.getId())) {
			currentPayment.setContent(currentPayment.getStatus() + " => " + newStatus.name());
		}
		Payment payment = save(currentPayment);
		return payment;
	}

	public Payment findById(String id) {
		Optional<Payment> optionalPayment = paymentRepository.findById(id);
		return optionalPayment.orElseThrow(
				() -> new RestException(PaymentCode.PAYMENT_NOT_FOUND, "Không tìm thấy giao dịch thanh toán"));
	}

	public Payment findByOrderId(String id) {
		Optional<Payment> optionalPayment = paymentRepository.findByOrderId(id);
		return optionalPayment.orElseThrow(
				() -> new RestException(PaymentCode.PAYMENT_NOT_FOUND, "Không tìm thấy giao dịch thanh toán"));
	}

	@Transactional
	public int updatePaymentStatus(String id, PaymentStatus status, Date updateDate) {
		return paymentRepository.updatePaymentStatus(id, status.name(), updateDate);
	}

	@Transactional
	public int updatePaymentStatus(String id, PaymentStatus status, PaymentStatus currentStatus, Date updateDate) {
		return paymentRepository.updatePaymentStatus(id, status.name(), currentStatus.name(), updateDate);
	}
	
	public int countPaymentByRefIdAndOrderId(String refId, String orderId, PaymentStatus status) {
		return paymentRepository.countPaymentByRefIdAndOrderId(refId, orderId, status != null ? status.name() : null);
	}

	public Optional<Payment> findPayment(String id, String refId, String parentId, TransactionType type, String bankCode, String status) {
		return paymentRepository.findPayment(id, refId, parentId, type.name(), bankCode, status);
	}
	
}
