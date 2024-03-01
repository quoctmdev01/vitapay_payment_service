package vn.paytech.payment.service.facade.payment.qr.execute.exception;

import lombok.Getter;
import vn.paytech.payment.common.JCode.PaymentResultCode;
import vn.paytech.payment.common.JConstants.PaymentStatus;
import vn.paytech.payment.common.ServiceResponseCode;
import vn.paytech.payment.io.emoney.EmoneyIpnResponseCode;

@Getter
public class EmoneyQrCodeMistakenPaymentException extends EmoneyQrCodeException {

	private PaymentStatus paymentStatus;

	public EmoneyQrCodeMistakenPaymentException(PaymentStatus paymentStatus, EmoneyIpnResponseCode emoneyIpnResponse,
			PaymentResultCode paymentResultCode, ServiceResponseCode serviceCode, String message, Object data) {
		super(emoneyIpnResponse, paymentResultCode, serviceCode, message, data);
		this.paymentStatus = paymentStatus;
	}

	public EmoneyQrCodeMistakenPaymentException(PaymentStatus paymentStatus, EmoneyIpnResponseCode emoneyIpnResponse,
			PaymentResultCode paymentResultCode, ServiceResponseCode serviceCode, String message) {
		super(emoneyIpnResponse, paymentResultCode, serviceCode, message);
		this.paymentStatus = paymentStatus;
	}

	public EmoneyQrCodeMistakenPaymentException(PaymentStatus paymentStatus, EmoneyIpnResponseCode emoneyIpnResponse,
			PaymentResultCode paymentResultCode, ServiceResponseCode serviceCode) {
		super(emoneyIpnResponse, paymentResultCode, serviceCode);
		this.paymentStatus = paymentStatus;
	}

}
