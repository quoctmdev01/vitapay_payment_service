package vn.paytech.payment.service.facade.fee.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import vn.paytech.payment.channel.CoreChannel;
import vn.paytech.payment.channel.CoreChannelFactory;
import vn.paytech.payment.common.JConstants.Method;
import vn.paytech.payment.entity.Order;
import vn.paytech.payment.io.fee.CalculatePaymentFeeRequest;
import vn.paytech.payment.security.OrderRequestAuthenticatorService;
import vn.paytech.payment.service.OrderService;
import vn.paytech.payment.service.facade.fee.FeeCalculator;
import vn.paytech.payment.service.facade.fee.PaymentFeeFacade;
import vn.paytech.payment.service.facade.fee.io.CalculateFeeData;

@Service
public class PaymentFeeFacadeImpl implements PaymentFeeFacade {

	@Autowired
	protected OrderService orderService;
	
	@Autowired
	protected OrderRequestAuthenticatorService orderRequestAuthenticatorService;
	
	@Autowired
	protected CoreChannelFactory coreChannelFactory;

	@Autowired
	private CommonPaymentFeeCalculator commonPaymentFeeCalculator;

	@Override
	public CalculateFeeData calculateFee(CalculatePaymentFeeRequest request) {
		// @formatter:off
		Order order = orderService.findById(request.getOrderId());
		orderRequestAuthenticatorService.validateRequest(order, request.getOrderKey());
		CoreChannel coreChannel = coreChannelFactory.createCoreChannel(order);
		return getPaymentFeeCalculator(request.getPaymentMethod()).calculateFee(order.getAmount(), coreChannel.getCorePromotion().calculatePromotionAmount(), request.getMethod(), order.getChannel());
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
