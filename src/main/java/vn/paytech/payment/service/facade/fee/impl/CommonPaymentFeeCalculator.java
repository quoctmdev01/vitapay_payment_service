package vn.paytech.payment.service.facade.fee.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import vn.paytech.payment.client.PaymentServiceClient;
import vn.paytech.payment.io.TemplateSettingVO;
import vn.paytech.payment.service.facade.fee.PaymentFeeCalculator;
import vn.paytech.payment.service.facade.fee.io.CalculatePaymentFee;

@Component
public class CommonPaymentFeeCalculator implements PaymentFeeCalculator {

	@Autowired
	protected PaymentServiceClient paymentServiceClient;

	@Override
	public CalculatePaymentFee calculatePaymentFee(long amount, long discount, String method, String channel) {
		// @formatter:off
		TemplateSettingVO templateSettingVO = paymentServiceClient.getTemplateSettingByChannelAndMethod(method, Math.max(amount - discount, 0), channel);
		long userFee = paymentServiceClient.getFeeFromTemplateSettingForUser(templateSettingVO, amount);
		long merchantFee = paymentServiceClient.getFeeFromTemplateSettingForMerchant(templateSettingVO, amount);
		return new CalculatePaymentFee(amount, Math.max(amount + userFee - discount, 0), discount, userFee, merchantFee);
		// @formatter:on
	}

}
