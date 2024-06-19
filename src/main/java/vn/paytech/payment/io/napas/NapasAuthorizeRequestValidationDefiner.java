package vn.paytech.payment.io.napas;

public interface NapasAuthorizeRequestValidationDefiner {

	public interface NapasAuthorizeRequestCardValidation extends NapasAuthorizeRequestValidationDefiner {

	}
	
	public interface NapasAuthorizeRequestAccountValidation extends NapasAuthorizeRequestValidationDefiner {

	}
	
	public interface NapasAuthorizeRequestTokenValidation extends NapasAuthorizeRequestValidationDefiner {
		
	}
}
