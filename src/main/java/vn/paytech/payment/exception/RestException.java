package vn.paytech.payment.exception;

import lombok.Getter;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.ServiceResponseCode;

@Getter
public class RestException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	private String status;

	private Object data;
	
//	public RestException(String message) {
//		super(message);
//		this.status = CommonCode.SYSTEM_ERROR.getCode();
//	}
	
	public RestException(String status, String message) {
		super(message);
		this.status = status;
	}

	public RestException(ServiceResponseCode serviceCode) {
		super(serviceCode.getName());
		this.status = serviceCode.getCode();
	}

	public RestException(ServiceResponseCode serviceCode, String message) {
		super(message);
		this.status = serviceCode.getCode();
	}
	
	public RestException(ServiceResponseCode serviceCode, String message, Object data) {
		super(serviceCode.getName());
		this.status = serviceCode.getCode();
		this.data = data;
	}

}
