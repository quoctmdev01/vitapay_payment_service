package vn.paytech.payment.service;

import java.util.Collection;
import java.util.List;

import vn.paytech.payment.common.JConstants.PromotionStatus;
import vn.paytech.payment.entity.Order;
import vn.paytech.payment.entity.Promotion;

public interface PromotionService {
    
    List<Promotion> getAllPromotionsByOrderId(String orderId);
    
    List<Promotion> findPromotions(Order order, PromotionStatus status);

    Promotion getPromotionById(Long id);

    Promotion createPromotion(Promotion promotion);

    Promotion updatePromotion(Promotion promotion);

    void deletePromotion(Long id);

	Promotion save(Promotion promotion);
	
	Promotion saveAndFlush(Promotion promotion);

	Promotion findByOrderIdAndCode(String orderId, String code);

	int deleteByOrderId(String id);

	List<Promotion> findByOrderId(String id);

	void moveDataToHistory(List<Promotion> promotions);
	
	public List<Promotion> findByCodeAndStatus(String code, String status);
	
	public List<Promotion> findPromotions(String orderId, Collection<String> codes, String status);
	
}
