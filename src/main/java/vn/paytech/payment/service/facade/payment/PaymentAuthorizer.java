package vn.paytech.payment.service.facade.payment;

import vn.paytech.payment.io.payment.PaymentAuthorizeResponse;
import vn.paytech.payment.io.payment.PaymentAuthorizeRequest;

public interface PaymentAuthorizer {

	PaymentAuthorizeResponse authorize(PaymentAuthorizeRequest authorizeRequest) throws Exception;
	
}
