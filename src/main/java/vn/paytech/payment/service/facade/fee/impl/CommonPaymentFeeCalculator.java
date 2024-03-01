package vn.paytech.payment.service.facade.fee.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import vn.paytech.payment.client.PaymentServiceClient;
import vn.paytech.payment.io.TemplateSettingVO;
import vn.paytech.payment.service.facade.fee.FeeCalculator;
import vn.paytech.payment.service.facade.fee.io.CalculateFeeData;

@Component
public class CommonPaymentFeeCalculator implements FeeCalculator {

	@Autowired
	protected PaymentServiceClient paymentServiceClient;

	@Override
	public CalculateFeeData calculateFee(long amount, long discount, String method, String channel) {
		// @formatter:off
		TemplateSettingVO templateSettingVO = paymentServiceClient.getTemplateSettingByChannelAndMethod(method, Math.max(amount - discount, 0), channel);
		long userFee = getFeeFromTemplateSettingForUser(templateSettingVO, amount);
		long merchantFee = getFeeFromTemplateSettingForMerchant(templateSettingVO, amount);
		return new CalculateFeeData(amount, Math.max(amount + userFee - discount, 0), discount, userFee, merchantFee);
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
