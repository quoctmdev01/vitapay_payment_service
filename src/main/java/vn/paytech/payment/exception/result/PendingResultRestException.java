package vn.paytech.payment.exception.result;

import vn.paytech.payment.common.ServiceResponseCode;
import vn.paytech.payment.exception.RestException;

public class PendingResultRestException extends RestException {

	private static final long serialVersionUID = 1L;

	public PendingResultRestException(ServiceResponseCode serviceCode, String message, Object data) {
		super(serviceCode, message, data);
	}

	public PendingResultRestException(ServiceResponseCode serviceCode, String message) {
		super(serviceCode, message);
	}

	public PendingResultRestException(ServiceResponseCode serviceCode) {
		super(serviceCode);
	}

	public PendingResultRestException(String status, String message) {
		super(status, message);
	}

}
