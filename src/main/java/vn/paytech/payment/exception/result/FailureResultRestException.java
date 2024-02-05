package vn.paytech.payment.exception.result;

import vn.paytech.payment.common.ServiceResponseCode;
import vn.paytech.payment.exception.RestException;

public class FailureResultRestException extends RestException {

	private static final long serialVersionUID = 1L;

	public FailureResultRestException(ServiceResponseCode serviceCode, String message, Object data) {
		super(serviceCode, message, data);
	}

	public FailureResultRestException(ServiceResponseCode serviceCode, String message) {
		super(serviceCode, message);
	}

	public FailureResultRestException(ServiceResponseCode serviceCode) {
		super(serviceCode);
	}

	public FailureResultRestException(String status, String message) {
		super(status, message);
	}

}
