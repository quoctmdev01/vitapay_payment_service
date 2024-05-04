package vn.paytech.payment.service.facade.payment.mpgs.exception;

import vn.paytech.payment.common.ServiceResponseCode;
import vn.paytech.payment.exception.RestException;

public class PaymentReviewException extends RestException {

	public PaymentReviewException(ServiceResponseCode serviceCode, String message, Object data) {
		super(serviceCode, message, data);
	}

	public PaymentReviewException(ServiceResponseCode serviceCode, String message) {
		super(serviceCode, message);
	}

	public PaymentReviewException(ServiceResponseCode serviceCode) {
		super(serviceCode);
	}

	public PaymentReviewException(String status, String message) {
		super(status, message);
	}

}
