package vn.paytech.payment.exception.result;

import vn.paytech.payment.common.ServiceResponseCode;
import vn.paytech.payment.exception.RestException;

public class FailedResultRestException extends RestException {

	private static final long serialVersionUID = 1L;

	public FailedResultRestException(ServiceResponseCode serviceCode, String message, Object data) {
		super(serviceCode, message, data);
	}

	public FailedResultRestException(ServiceResponseCode serviceCode, String message) {
		super(serviceCode, message);
	}

	public FailedResultRestException(ServiceResponseCode serviceCode) {
		super(serviceCode);
	}

	public FailedResultRestException(String status, String message) {
		super(status, message);
	}

}
