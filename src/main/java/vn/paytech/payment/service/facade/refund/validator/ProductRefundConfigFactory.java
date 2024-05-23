package vn.paytech.payment.service.facade.refund.validator;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class ProductRefundConfigFactory {

	@Autowired
	protected CommonRefundValidatorConfig commonRefundValidatorConfig;

	@Autowired
	protected TopupRefundValidatorConfig topupRefundValidatorConfig;

	public RefundValidatorConfig getRefundValidatorConfig(String providerCode) {
		switch (providerCode.toUpperCase()) {
		case "TOPUP":
		case "VOUCHER":
		case "EVOUCHER":
			return topupRefundValidatorConfig;
		}
		return commonRefundValidatorConfig;
	}

}
