package vn.paytech.payment.repository;

import java.util.Date;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import vn.paytech.payment.entity.Order;

@Repository
@Transactional
public interface OrderRepository extends JpaRepository<Order, String> {

	@Modifying
	@Query(value = "UPDATE Order o SET o.status = :status, o.updateDate = :updateDate WHERE o.id = :id AND o.status != :status")
	int updateOrderStatus(String id, String status, Date updateDate);
	
	@Modifying
	@Query(value = "UPDATE Order o SET o.status = :status, o.updateDate = :updateDate WHERE o.id = :id AND o.status = :currentStatus")
	int updateOrderStatus(String id, String status, String currentStatus,  Date updateDate);
	
}
