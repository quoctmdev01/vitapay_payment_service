package vn.paytech.payment.repository;

import java.util.Date;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import vn.paytech.payment.entity.Order;

@Repository
@Transactional
public interface OrderRepository extends JpaRepository<Order, String> {
	
	@Query(value = "SELECT o FROM Order o WHERE (:id IS NULL OR o.id = :id) AND (:refId IS NULL OR o.refId = :refId) AND (:channel IS NULL OR o.channel = :channel) AND (:status IS NULL OR o.status = :status)")
	Optional<Order> findOrder(String id, String refId, String channel, String status);

	@Modifying
	@Query(value = "UPDATE Order o SET o.status = :status, o.updateDate = :updateDate WHERE o.id = :id AND o.status != :status")
	int updateOrderStatus(String id, String status, Date updateDate);
	
	@Modifying
	@Query(value = "UPDATE Order o SET o.status = :status, o.updateDate = :updateDate WHERE o.id = :id AND o.status = :currentStatus")
	int updateOrderStatus(String id, String status, String currentStatus,  Date updateDate);
	
	@Modifying
	@Query(value = "UPDATE Order o SET o.status = :status, o.updateDate = :updateDate WHERE o.status = :currentStatus AND o.availableOn < :updateDate AND o.createDate >= :fromDate")
	int updateOrderTimeout(Date fromDate, String status, String currentStatus, Date updateDate);
	
}
