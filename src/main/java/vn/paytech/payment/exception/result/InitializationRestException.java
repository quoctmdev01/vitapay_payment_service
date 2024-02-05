package vn.paytech.payment.exception.result;

import vn.paytech.payment.common.ServiceResponseCode;
import vn.paytech.payment.exception.RestException;

public class InitializationRestException extends RestException {

	private static final long serialVersionUID = 1L;

	public InitializationRestException(ServiceResponseCode serviceCode, String message, Object data) {
		super(serviceCode, message, data);
	}

	public InitializationRestException(ServiceResponseCode serviceCode, String message) {
		super(serviceCode, message);
	}

	public InitializationRestException(ServiceResponseCode serviceCode) {
		super(serviceCode);
	}

	public InitializationRestException(String status, String message) {
		super(status, message);
	}

}
 