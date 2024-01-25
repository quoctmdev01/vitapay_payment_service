package vn.paytech.payment.service.facade.fee.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import vn.paytech.payment.client.PaymentServiceClient;
import vn.paytech.payment.io.TemplateSettingVO;
import vn.paytech.payment.service.facade.fee.PaymentFeeCalculator;
import vn.paytech.payment.service.facade.fee.io.CalculatePaymentFee;

@Component
public class CommonRefundFeeCalculator implements PaymentFeeCalculator {

	@Autowired
	protected PaymentServiceClient paymentServiceClient;

	@Override
	public CalculatePaymentFee calculatePaymentFee(long amount, long discount, String method, String channel) {
		// @formatter:off
		TemplateSettingVO templateSettingVO = paymentServiceClient.getTemplateSettingByChannelAndMethod(method, Math.max(amount - discount, 0), channel);
		long userFee = getRefundFeeFromTemplateSettingForUser(templateSettingVO, amount);
		long merchantFee = getRefundFeeFromTemplateSettingForMerchant(templateSettingVO, amount);
		return new CalculatePaymentFee(amount, Math.max(amount + userFee - discount, 0), discount, userFee, merchantFee);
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
