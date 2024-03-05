package vn.paytech.payment.service.facade.payment.napas;

import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import vn.paytech.payment.io.AuthorizeVO;
import vn.paytech.payment.io.napas.NapasAuthorizeRequest;
import vn.paytech.payment.io.napas.NapasIpnRequest;
import vn.paytech.payment.outbox.napas.NapasPaymentOutboxData;
import vn.paytech.payment.service.facade.payment.napas.authorize.NapasPaymentAuthorizer;
import vn.paytech.payment.service.facade.payment.napas.execute.NapasPaymentExecutor;

@Service
@RequiredArgsConstructor
public class NapasPaymentFacade {

	protected final NapasPaymentAuthorizer napasPaymentAuthorizer;
	protected final NapasPaymentExecutor napasPaymentExecutor;

	public AuthorizeVO authorize(NapasAuthorizeRequest request, String orderKey) throws Exception {
		return napasPaymentAuthorizer.authorize(request, orderKey);
	}

	public String approve(NapasIpnRequest ipnRequest) throws Exception {
		return napasPaymentExecutor.execute(ipnRequest);
	}

	public void inquiryNapasPayment(NapasPaymentOutboxData outboxData) throws Exception {
		napasPaymentExecutor.inquiryNapasPayment(outboxData);
	}

}
