package vn.paytech.payment.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import vn.paytech.payment.entity.PromotionHistory;

@Repository
public interface PromotionHistoryRepository extends JpaRepository<PromotionHistory, Long> {

	List<PromotionHistory> getPromotionByOrderId(String orderId);

	PromotionHistory findByOrderIdAndCode(String orderId, String code);

	@Transactional
    @Modifying
    @Query("DELETE FROM Promotion p WHERE p.order.id = :orderId")
    int deleteByOrderId(String orderId);

	List<PromotionHistory> findByOrderId(String orderId);
}

