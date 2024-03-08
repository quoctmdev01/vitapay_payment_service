package vn.paytech.payment.service.facade.fee.impl;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import vn.paytech.payment.common.JConstants.Method;
import vn.paytech.payment.common.JConstants.PromotionStatus;
import vn.paytech.payment.entity.Order;
import vn.paytech.payment.entity.Promotion;
import vn.paytech.payment.io.fee.CalculatePaymentFeeRequest;
import vn.paytech.payment.io.promotion.PromotionVO;
import vn.paytech.payment.security.OrderRequestAuthenticatorService;
import vn.paytech.payment.service.OrderService;
import vn.paytech.payment.service.PromotionService;
import vn.paytech.payment.service.facade.fee.FeeCalculator;
import vn.paytech.payment.service.facade.fee.PaymentFeeFacade;
import vn.paytech.payment.service.facade.fee.io.CalculateFeeData;

@Service
public class PaymentFeeFacadeImpl implements PaymentFeeFacade {

	@Autowired
	protected OrderService orderService;
	
	@Autowired
	protected PromotionService promotionService;
	
	@Autowired
	protected OrderRequestAuthenticatorService orderRequestAuthenticatorService;

	@Autowired
	private CommonPaymentFeeCalculator commonPaymentFeeCalculator;

	@Override
	public CalculateFeeData calculateFee(CalculatePaymentFeeRequest request) {
		// @formatter:off
		Order order = orderService.findById(request.getOrderId());
		orderRequestAuthenticatorService.validateRequest(order, request.getOrderKey());
		List<PromotionVO> promotionVOs = promotionService.findPromotions(order, PromotionStatus.AUTHORIZED).stream().map(Promotion::getVO).collect(Collectors.toList());
		long discountAmount = promotionVOs.stream().mapToLong(PromotionVO::getAmount).sum();
		return getPaymentFeeCalculator(request.getPaymentMethod()).calculateFee(order.getAmount(), discountAmount, request.getMethod(), order.getChannel());
		// @formatter:on
	}

	@Override
	public CalculateFeeData calculateFee(long amount, long discount, String method, String channel) {
		return getPaymentFeeCalculator(Method.valueOf(method)).calculateFee(amount, discount, method, channel);
	}

	protected FeeCalculator getPaymentFeeCalculator(Method method) {
		return commonPaymentFeeCalculator;
	}

}
