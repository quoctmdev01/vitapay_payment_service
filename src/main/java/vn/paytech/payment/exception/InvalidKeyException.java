package vn.paytech.payment.exception;

import vn.paytech.payment.common.JCode.CommonCode;

public class InvalidKeyException extends RestException {

	public InvalidKeyException(String message) {
		super(CommonCode.SIGN_INVALID, message);
	}

	public InvalidKeyException(String tenantKey, String status, String message) {
		super(CommonCode.SIGN_INVALID, message);
	}
}
