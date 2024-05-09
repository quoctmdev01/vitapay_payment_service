package vn.paytech.payment.service;

import java.util.Date;
import java.util.List;
import java.util.Optional;

import javax.transaction.Transactional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import vn.paytech.payment.common.JConstants.OutboxEventStatus;
import vn.paytech.payment.entity.ZaloPayPaymentOutboxEvent;
import vn.paytech.payment.outbox.OutboxEventProjection;
import vn.paytech.payment.repository.ZaloPayPaymentOutboxEventRepository;

@Service
public class ZaloPayPaymentOutboxEventService {

	@Autowired
	private ZaloPayPaymentOutboxEventRepository zaloPayPaymentOutboxEventRepository;
	
	public Optional<ZaloPayPaymentOutboxEvent> findById(String id) {
		return zaloPayPaymentOutboxEventRepository.findById(id);
	}

	public ZaloPayPaymentOutboxEvent save(ZaloPayPaymentOutboxEvent entity) {
		return zaloPayPaymentOutboxEventRepository.save(entity);
	}

	public List<ZaloPayPaymentOutboxEvent> findOutboxEvent(String id, OutboxEventStatus status,
			Date minUpdatedTime) {
		return zaloPayPaymentOutboxEventRepository.findOutboxEvent(id, status, minUpdatedTime);
	}

	public List<OutboxEventProjection> findOutboxEventProjection(String id, OutboxEventStatus status, Integer maxReload,
			Date maxUpdatedTime) {
		return zaloPayPaymentOutboxEventRepository.findOutboxEventProjection(id, status.name(), maxReload,
				maxUpdatedTime, new Date());
	}

	@Transactional
	public int updateOutboxEventStatus(String id, OutboxEventStatus status, OutboxEventStatus currentStatus,
			Date updatedTime) {
		return zaloPayPaymentOutboxEventRepository.updateOutboxEventStatus(id, status, currentStatus,
				updatedTime);
	}

	@Transactional
	public int deleteOutboxEvent(String id) {
		return zaloPayPaymentOutboxEventRepository.deleteOutboxEvent(id);
	}

}
