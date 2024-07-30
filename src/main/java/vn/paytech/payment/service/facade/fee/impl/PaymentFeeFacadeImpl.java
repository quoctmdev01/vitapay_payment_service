package vn.paytech.payment.service.facade.fee.impl;

import java.util.Arrays;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import vn.paytech.payment.common.JConstants.Method;
import vn.paytech.payment.common.JConstants.PromotionStatus;
import vn.paytech.payment.entity.Order;
import vn.paytech.payment.entity.Promotion;
import vn.paytech.payment.io.fee.CalculatePaymentFeeRequest;
import vn.paytech.payment.io.fee.MerchantCalculatePaymentFeeRequest;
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
		long discount = Optional.ofNullable(request.getPromotionCodes())
							.filter(str -> str.length > 0)
							.map(codes -> 
								promotionService.findPromotions(order.getId(), Arrays.asList(codes), PromotionStatus.AUTHORIZED.name())
									.stream()
									.mapToLong(Promotion::getAmount)
									.sum()
							)
							.orElse(0l);
		return getPaymentFeeCalculator(request.getPaymentMethod()).calculateFee(order.getAmount(), discount, request.getPaymentMethod(), order.getChannel());
		// @formatter:on
	}

	@Override
	public CalculateFeeData calculateFee(long amount, long discount, Method method, String channel) {
		return getPaymentFeeCalculator(method).calculateFee(amount, discount, method, channel);
	}

	@Override
	public CalculateFeeData calculateFee(MerchantCalculatePaymentFeeRequest request, String channel) {
		return getPaymentFeeCalculator(request.getPaymentMethod()).calculateFee(request.getAmount(), 0, request.getPaymentMethod(), channel);
	}

	protected FeeCalculator getPaymentFeeCalculator(Method method) {
		return commonPaymentFeeCalculator;
	}

}
