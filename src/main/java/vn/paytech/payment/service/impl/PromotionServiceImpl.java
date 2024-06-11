package vn.paytech.payment.service.impl;

import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import brave.Tracer;
import vn.paytech.payment.common.JConstants.PromotionStatus;
import vn.paytech.payment.entity.Order;
import vn.paytech.payment.entity.Promotion;
import vn.paytech.payment.entity.PromotionHistory;
import vn.paytech.payment.repository.PromotionHistoryRepository;
import vn.paytech.payment.repository.PromotionRepository;
import vn.paytech.payment.service.PromotionService;

@Service
public class PromotionServiceImpl implements PromotionService {

    private final PromotionRepository promotionRepository;
    private final PromotionHistoryRepository promotionHistoryRepository;
    
    @Autowired
	protected Tracer tracer;

    @Autowired
    public PromotionServiceImpl(PromotionRepository promotionRepository, PromotionHistoryRepository promotionHistoryRepository) {
        this.promotionRepository = promotionRepository;
        this.promotionHistoryRepository = promotionHistoryRepository;
    }

    @Override
    public List<Promotion> getAllPromotionsByOrderId(String orderId) {
        return promotionRepository.getPromotionByOrderId(orderId);
    }
    
    @Override
    public List<Promotion> findPromotions(Order order, PromotionStatus status) {
    	return promotionRepository.findPromotions(order, status.name());
    }

    @Override
    public Promotion getPromotionById(Long id) {
        return promotionRepository.findById(id).orElse(null);
    }

    @Override
    public Promotion createPromotion(Promotion promotion) {
        return promotionRepository.save(promotion);
    }

    @Override
    public Promotion updatePromotion(Promotion promotion) {
    	return promotionRepository.save(promotion);
    }

    @Override
    public void deletePromotion(Long id) {
    	promotionRepository.deleteById(id);
    }

	@Override
	public Promotion save(Promotion promotion) {
		return promotionRepository.save(promotion);
	}
	
	@Override
	public Promotion saveAndFlush(Promotion promotion) {
		return promotionRepository.saveAndFlush(promotion);
	}

	@Override
	public Promotion findByOrderIdAndCode(String orderId, String code) {
		return promotionRepository.findByOrderIdAndCode(orderId, code);
	}

	@Override
	public int deleteByOrderId(String orderId) {
		return promotionRepository.deleteByOrderId(orderId);
	}

	@Override
	public List<Promotion> findByOrderId(String orderId) {
		return promotionRepository.findByOrderId(orderId);
	}
	
	@Override
	public void moveDataToHistory(List<Promotion> promotions) {
		String traceId = tracer.currentSpan().context().traceIdString();
        // Copy data to PromotionHistory
        List<PromotionHistory> promotionHistoryList = promotions.stream()
                .map(promotion -> {
                    PromotionHistory history = new PromotionHistory(promotion);
                    history.setTraceId(traceId);

                    return history;
                })
                .collect(Collectors.toList());

        // Lưu vào PromotionHistory và xóa từ Promotion
        promotionHistoryRepository.saveAll(promotionHistoryList);
        promotionRepository.deleteAll(promotions);
    }

	@Override
	public List<Promotion> findByCodeAndStatus(String code, String status) {
		return promotionRepository.findByCodeAndStatus(code, status);
	}
	
	@Override
	public List<Promotion> findPromotions(String orderId, Collection<String> codes, String status) {
		return promotionRepository.findPromotions(orderId, codes, status);
	}
	
}
