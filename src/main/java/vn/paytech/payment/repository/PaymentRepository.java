package vn.paytech.payment.repository;

import java.util.Date;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import vn.paytech.payment.entity.Payment;

@Repository
@Transactional
public interface PaymentRepository extends JpaRepository<Payment, String> {

	Optional<Payment> findByOrderId(String id);

	@Modifying
	@Query(value = "UPDATE Payment p SET p.status = :status, p.updateDate = :updateDate WHERE p.id = :id AND p.status != :status")
	int updatePaymentStatus(String id, String status, Date updateDate);

	@Modifying
	@Query(value = "UPDATE Payment p SET p.status = :status, p.updateDate = :updateDate WHERE p.id = :id AND p.status = :currentStatus")
	int updatePaymentStatus(String id, String status, String currentStatus, Date updateDate);

	// @formatter:off
	@Query(value = "SELECT COUNT(p.id) FROM Payment p WHERE (:refId IS NULL OR p.refId = :refId) AND (:orderId IS NULL OR p.orderId = :orderId) AND (:status IS NULL OR p.status = :status)")
	int countPaymentByRefIdAndOrderId(String refId, String orderId, String status);
	// @formatter:on

}
