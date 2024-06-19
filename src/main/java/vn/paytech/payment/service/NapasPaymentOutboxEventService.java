package vn.paytech.payment.service;

import java.util.Date;
import java.util.List;
import java.util.Optional;

import javax.transaction.Transactional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import vn.paytech.payment.common.JConstants.OutboxEventStatus;
import vn.paytech.payment.entity.NapasPaymentOutboxEvent;
import vn.paytech.payment.outbox.OutboxEventProjection;
import vn.paytech.payment.repository.NapasPaymentOutboxEventRepository;

@Service
public class NapasPaymentOutboxEventService {

	@Autowired
	private NapasPaymentOutboxEventRepository napasPaymentOutboxEventRepository;

	public NapasPaymentOutboxEvent save(NapasPaymentOutboxEvent entity) {
		return napasPaymentOutboxEventRepository.save(entity);
	}
	
	public Optional<NapasPaymentOutboxEvent> findById(String id) {
		return napasPaymentOutboxEventRepository.findById(id);
	}

	public List<NapasPaymentOutboxEvent> findNapasPaymentOutboxEvent(String id, OutboxEventStatus status,
			Date minUpdatedTime) {
		return napasPaymentOutboxEventRepository.findNapasPaymentOutboxEvent(id, status, minUpdatedTime);
	}

	public List<OutboxEventProjection> findOutboxEventProjection(String id, OutboxEventStatus status, Integer maxReload,
			Date maxUpdatedTime) {
		return napasPaymentOutboxEventRepository.findOutboxEventProjection(id, status.name(), maxReload,
				maxUpdatedTime, new Date());
	}

	@Transactional
	public int updateNapasPaymentOutboxEventStatus(String id, OutboxEventStatus status, OutboxEventStatus currentStatus,
			Date updatedTime) {
		return napasPaymentOutboxEventRepository.updateNapasPaymentOutboxEventStatus(id, status, currentStatus,
				updatedTime);
	}
	
	@Transactional
	public int deleteNapasPaymentOutboxEvent(String id) {
		return napasPaymentOutboxEventRepository.deleteNapasPaymentOutboxEvent(id);
	}

}
