package vn.paytech.payment.service.facade.fee.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import vn.paytech.payment.client.PaymentServiceClient;
import vn.paytech.payment.common.JConstants.Method;
import vn.paytech.payment.io.TemplateSettingVO;
import vn.paytech.payment.service.facade.fee.FeeCalculator;
import vn.paytech.payment.service.facade.fee.io.CalculateFeeData;

@Component
public class CommonPaymentFeeCalculator implements FeeCalculator {

	@Autowired
	protected PaymentServiceClient paymentServiceClient;

	@Override
	public CalculateFeeData calculateFee(long amount, long discount, Method method, String channel) {
		// @formatter:off
		long paymentAmount = Math.max(amount - discount, 0);
		TemplateSettingVO templateSettingVO = paymentServiceClient.getTemplateSettingByChannelAndMethod(method.name(), paymentAmount , channel);
		long userFee = getFeeFromTemplateSettingForUser(templateSettingVO, paymentAmount);
		long merchantFee = getFeeFromTemplateSettingForMerchant(templateSettingVO, paymentAmount);
		return CalculateFeeData.builder()
					.amount(amount)
					.paymentAmount(Math.max(paymentAmount + userFee, 0))
					.discount(discount)
					.userFee(userFee)
					.merchantFee(merchantFee)
					.method(method)
					.build();
		// @formatter:on
	}

	public Long getFeeFromTemplateSettingForUser(TemplateSettingVO templateSettingVO, Long amount) {
		Long fee = 0L;

		if (templateSettingVO != null) {
			// tính phí theo công thức
			double feeDouble = (templateSettingVO.getTransactionProcessingFee()
					+ (templateSettingVO.getPaymentFee() * amount) / 100.0)
					* (templateSettingVO.getUserFeePercent() / 100.0);

			// làm tròn lên
			fee = (long) Math.ceil(feeDouble);
		}

		return fee;
	}

	public Long getFeeFromTemplateSettingForMerchant(TemplateSettingVO templateSettingVO, Long amount) {
		Long fee = 0L;

		if (templateSettingVO != null) {
			// tính phí theo công thức
			double feeDouble = (templateSettingVO.getTransactionProcessingFee()
					+ (templateSettingVO.getPaymentFee() * amount) / 100.0)
					* (1 - (templateSettingVO.getUserFeePercent() / 100.0));

			// làm tròn lên
			fee = (long) Math.ceil(feeDouble);
		}

		return fee;
	}

}
