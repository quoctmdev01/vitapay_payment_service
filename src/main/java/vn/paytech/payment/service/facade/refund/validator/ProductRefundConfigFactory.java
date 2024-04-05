package vn.paytech.payment.service.facade.refund.validator;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.exception.RestException;

@Service
public class ProductRefundConfigFactory {

	@Autowired
	protected CommonRefundValidatorConfig commonRefundValidatorConfig;

	@Autowired
	protected TopupRefundValidatorConfig topupRefundValidatorConfig;

	public RefundValidatorConfig getRefundValidatorConfig(String providerCode) {
		switch (providerCode.toUpperCase()) {
		case "TOPUP":
			return topupRefundValidatorConfig;
		case "EVN":
		case "BILL":
			return commonRefundValidatorConfig;
		}
		throw new RestException(CommonCode.FEATURE_NOT_AVAILABLE,
				"Chưa cấu hình hoàn cho " + providerCode + ". Vui lòng liên hệ Paytech!");
	}

}
