package vn.paytech.payment.service.facade.payment.qr.execute.exception;

import lombok.Getter;
import vn.paytech.payment.common.JCode.PaymentResultCode;
import vn.paytech.payment.common.ServiceResponseCode;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.io.emoney.EmoneyIpnResponseCode;

@Getter
public class EmoneyQrCodeException extends RestException {

	private EmoneyIpnResponseCode emoneyIpnResponse;
	private PaymentResultCode paymentResultCode;

	public EmoneyQrCodeException(EmoneyIpnResponseCode emoneyIpnResponse, PaymentResultCode paymentResultCode,
			ServiceResponseCode serviceCode, String message, Object data) {
		super(serviceCode, message, data);
		this.emoneyIpnResponse = emoneyIpnResponse;
		this.paymentResultCode = paymentResultCode;
	}

	public EmoneyQrCodeException(EmoneyIpnResponseCode emoneyIpnResponse, PaymentResultCode paymentResultCode,
			ServiceResponseCode serviceCode, String message) {
		super(serviceCode, message);
		this.emoneyIpnResponse = emoneyIpnResponse;
		this.paymentResultCode = paymentResultCode;
	}

	public EmoneyQrCodeException(EmoneyIpnResponseCode emoneyIpnResponse, PaymentResultCode paymentResultCode,
			ServiceResponseCode serviceCode) {
		super(serviceCode);
		this.emoneyIpnResponse = emoneyIpnResponse;
		this.paymentResultCode = paymentResultCode;
	}

}
