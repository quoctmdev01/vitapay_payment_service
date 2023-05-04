package vn.paytech.provider.gateway.exception;

import lombok.Getter;
import vn.paytech.provider.gateway.common.JCode.*;

@Getter
public class RestException extends RuntimeException{
	
	private static final long serialVersionUID = 1L;
	
	private Object data;

	public RestException(String message) {
		super(message);
	}
	
	public RestException(TraceCode message) {
		super(message.code);
	}

	public RestException(String status, String message) {
		 super(status, new Throwable(message));
	}
	
//	public RestException(UserCode message) {
//		super(message.code);
//	}
	
	public RestException(MerchantCode message) {
		super(message.code);
	}
	
	public RestException(MerchantCode message, Object data) {
		super(message.code);
		this.data = data;
	}
	
	public RestException(OrderCode message) {
		super(message.code);
	}
//	
//	public RestException(WalletCode message) {
//		super(message.code);
//	}
//	
//	public RestException(BankCode message) {
//		super(message.code);
//	}
//	
//	public RestException(NotifyCode message) {
//		super(message.code);
//	}
	
	public RestException(CommonCode message) {
		super(message.code);
	}
	
	public RestException(ProviderCode message) {
		super(message.code);
	}
	
	public RestException(EvnSpcProviderCode message) {
		super(message.code);
	}

	public RestException(EvnCode message) {
		super(message.code);
	}
}
