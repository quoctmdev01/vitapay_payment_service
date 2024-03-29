package vn.paytech.payment.service;

import java.util.Date;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import vn.paytech.payment.common.JConstants.OutboxEventStatus;
import vn.paytech.payment.entity.MpgsPaymentOutboxEvent;
import vn.paytech.payment.outbox.OutboxEventProjection;
import vn.paytech.payment.repository.MpgsPaymentOutboxEventRepository;

@Service
public class MpgsPaymentOutboxEventService {

	@Autowired
	private MpgsPaymentOutboxEventRepository mpgsPaymentOutboxEventRepository;

	public MpgsPaymentOutboxEvent save(MpgsPaymentOutboxEvent entity) {
		return mpgsPaymentOutboxEventRepository.save(entity);
	}

	public List<MpgsPaymentOutboxEvent> findMpgsPaymentOutboxEvent(String id, OutboxEventStatus status,
			Date minUpdatedTime) {
		return mpgsPaymentOutboxEventRepository.findMpgsPaymentOutboxEvent(id, status, minUpdatedTime);
	}

	public List<OutboxEventProjection> findOutboxEventProjection(String id, OutboxEventStatus status, Integer maxReload,
			Date maxUpdatedTime) {
		return mpgsPaymentOutboxEventRepository.findOutboxEventProjection(id, status.name(), maxReload, maxUpdatedTime,
				new Date());
	}

	public int updateMpgsPaymentOutboxEventStatus(String id, OutboxEventStatus status, OutboxEventStatus currentStatus,
			Date updatedTime) {
		return mpgsPaymentOutboxEventRepository.updateMpgsPaymentOutboxEventStatus(id, status, currentStatus,
				updatedTime);
	}

	public int deleteMpgsPaymentOutboxEvent(String id) {
		return mpgsPaymentOutboxEventRepository.deleteMpgsPaymentOutboxEvent(id);
	}

}
