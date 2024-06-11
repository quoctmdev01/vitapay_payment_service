package vn.paytech.payment.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import vn.paytech.payment.entity.Order;
import vn.paytech.payment.entity.Promotion;

@Repository
public interface PromotionRepository extends JpaRepository<Promotion, Long> {

	List<Promotion> getPromotionByOrderId(String orderId);
	
	@Query(value = "SELECT p FROM Promotion p WHERE p.order = :order AND p.status = :status")
	List<Promotion> findPromotions(Order order, String status);

	Promotion findByOrderIdAndCode(String orderId, String code);

	@Transactional
    @Modifying
    @Query("DELETE FROM Promotion p WHERE p.order.id = :orderId")
    int deleteByOrderId(String orderId);

	List<Promotion> findByOrderId(String orderId);
	
	List<Promotion> findByCodeAndStatus(String code, String status);
	
	@Query(value = "SELECT new vn.paytech.payment.entity.Promotion(p.id, p.code, p.serial, p.amount, p.status) FROM Promotion p JOIN p.order o WHERE o.id = :orderId AND p.code IN :codes AND p.status = :status")
	List<Promotion> findPromotions(String orderId, Collection<String> codes, String status);
	
}

