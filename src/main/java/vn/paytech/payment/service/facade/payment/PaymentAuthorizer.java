package vn.paytech.payment.service.facade.payment;

import vn.paytech.payment.io.payment.AuthorizeVO;
import vn.paytech.payment.io.payment.PaymentAuthorizeRequest;

public interface PaymentAuthorizer {

	AuthorizeVO authorize(PaymentAuthorizeRequest authorizeRequest) throws Exception;
	
}
