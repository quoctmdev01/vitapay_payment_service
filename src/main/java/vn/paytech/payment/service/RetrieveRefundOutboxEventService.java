package vn.paytech.payment.service;

import java.util.Date;
import java.util.List;
import java.util.Optional;

import javax.transaction.Transactional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import vn.paytech.payment.common.JConstants.OutboxEventStatus;
import vn.paytech.payment.entity.RetrieveRefundOutboxEvent;
import vn.paytech.payment.outbox.OutboxEventProjection;
import vn.paytech.payment.repository.RetrieveRefundOutboxEventRepository;

@Service
public class RetrieveRefundOutboxEventService {

	@Autowired
	private RetrieveRefundOutboxEventRepository repository;

	public Optional<RetrieveRefundOutboxEvent> findById(String id) {
		return repository.findById(id);
	}

	public RetrieveRefundOutboxEvent save(RetrieveRefundOutboxEvent entity) {
		return repository.save(entity);
	}

	public List<RetrieveRefundOutboxEvent> findOutboxEvent(String id, OutboxEventStatus status, Date minUpdatedTime) {
		return repository.findOutboxEvent(id, status, minUpdatedTime);
	}

	public List<OutboxEventProjection> findOutboxEventProjection(String id, OutboxEventStatus status, Integer maxReload,
			Date maxUpdatedTime) {
		return repository.findOutboxEventProjection(id, status.name(), maxReload, maxUpdatedTime, new Date());
	}

	@Transactional
	public int updateOutboxEventStatus(String id, OutboxEventStatus status, OutboxEventStatus currentStatus,
			Date updatedTime) {
		return repository.updateOutboxEventStatus(id, status, currentStatus, updatedTime);
	}

	@Transactional
	public int deleteOutboxEvent(String id) {
		return repository.deleteOutboxEvent(id);
	}

}
