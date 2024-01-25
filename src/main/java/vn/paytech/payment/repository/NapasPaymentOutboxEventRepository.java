package vn.paytech.payment.repository;

import java.util.Date;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import vn.paytech.payment.common.JConstants.OutboxEventStatus;
import vn.paytech.payment.entity.NapasPaymentOutboxEvent;
import vn.paytech.payment.outbox.OutboxEventProjection;

public interface NapasPaymentOutboxEventRepository extends JpaRepository<NapasPaymentOutboxEvent, String> {

	// @formatter:off
	@Query(value = "SELECT e FROM NapasPaymentOutboxEvent e WHERE (:id IS NULL OR e.id = :id) AND (:status IS NULL OR e.status = :status) AND (:maxUpdatedTime IS NULL OR e.updatedTime <= :maxUpdatedTime)")
	List<NapasPaymentOutboxEvent> findNapasPaymentOutboxEvent(String id, OutboxEventStatus status, Date maxUpdatedTime);
	// @formatter:on

	// @formatter:off
	@Modifying
	@Query(value = "UPDATE NapasPaymentOutboxEvent e SET e.status = :status, e.updatedTime = :updatedTime WHERE e.id = :id AND e.status = :currentStatus")
	int updateNapasPaymentOutboxEventStatus(String id, OutboxEventStatus status, OutboxEventStatus currentStatus, Date updatedTime);
	// @formatter:on

	/**
	 * Lấy danh sách outbox event và cập nhật reload += 1
	 */
	// @formatter:off
	@Query(value = 
			"UPDATE " +
			"outbox_schema.napas_payment_outbox_event " + 
			"SET reload = reload + 1, updated_time = :currentTime " + 
			"WHERE (:id IS NULL OR id = CAST(:id AS text)) AND (:status IS NULL OR status = :status) AND (:maxReload IS NULL OR reload < :maxReload) AND (COALESCE(:maxUpdatedTime, null) IS NULL OR updated_time < :maxUpdatedTime) " + 
			"RETURNING id, trace_id AS \"traceId\", status, data, reload, created_time AS \"createdTime\", updated_time AS \"updatedTime\"", nativeQuery = true)
	List<OutboxEventProjection> findOutboxEventProjection(String id, String status, Integer maxReload, Date maxUpdatedTime, Date currentTime);
	// @formatter:on

	@Modifying
	@Query(value = "DELETE NapasPaymentOutboxEvent e WHERE e.id = :id")
	int deleteNapasPaymentOutboxEvent(String id);
	
}
