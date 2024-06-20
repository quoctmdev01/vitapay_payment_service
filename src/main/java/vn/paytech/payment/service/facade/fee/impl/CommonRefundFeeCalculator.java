package vn.paytech.payment.service.facade.fee.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import vn.paytech.payment.client.PaymentServiceClient;
import vn.paytech.payment.common.JConstants.Method;
import vn.paytech.payment.io.TemplateSettingVO;
import vn.paytech.payment.service.facade.fee.FeeCalculator;
import vn.paytech.payment.service.facade.fee.io.CalculateFeeData;

@Component
public class CommonRefundFeeCalculator implements FeeCalculator {

	@Autowired
	protected PaymentServiceClient paymentServiceClient;

	@Override
	public CalculateFeeData calculateFee(long amount, long discount, Method method, String channel) {
		// @formatter:off
		TemplateSettingVO templateSettingVO = paymentServiceClient.getTemplateSettingByChannelAndMethod(method.name(), Math.max(amount - discount, 0), channel);
		long userFee = getRefundFeeFromTemplateSettingForUser(templateSettingVO, amount);
		long merchantFee = getRefundFeeFromTemplateSettingForMerchant(templateSettingVO, amount);
		return CalculateFeeData.builder()
					.amount(amount)
					.paymentAmount(Math.max(amount + userFee - discount, 0))
					.discount(discount)
					.userFee(userFee)
					.merchantFee(merchantFee)
					.build();
		// @formatter:on
	}

	/**
	 * Tính phí hoàn cho user
	 */
	protected Long getRefundFeeFromTemplateSettingForUser(TemplateSettingVO templateSettingVO, Long amount) {
		Long fee = 0L;
		if (templateSettingVO != null) {
			double feeDouble = (templateSettingVO.getRefundFee() * amount / 100.0
					- templateSettingVO.getRefundProcessingFee())
					* (templateSettingVO.getUserRefundFeePercent() / 100.0);
			fee = feeDouble >= 0 ? (long) Math.ceil(feeDouble) : (long) Math.floor(feeDouble);
		}
		return fee;
	}

	/**
	 * Tính phí hoàn cho merchant
	 */
	protected Long getRefundFeeFromTemplateSettingForMerchant(TemplateSettingVO templateSettingVO, Long amount) {
		Long fee = 0L;
		if (templateSettingVO != null) {
			double feeDouble = (templateSettingVO.getRefundFee() * amount / 100.0
					- templateSettingVO.getRefundProcessingFee())
					* (1 - (templateSettingVO.getUserRefundFeePercent() / 100.0));
			fee = feeDouble >= 0 ? (long) Math.ceil(feeDouble) : (long) Math.floor(feeDouble);
		}
		return fee;
	}

}
