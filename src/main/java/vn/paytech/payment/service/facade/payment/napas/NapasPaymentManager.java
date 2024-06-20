package vn.paytech.payment.service.facade.payment.napas;

import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import vn.paytech.payment.io.napas.NapasIpnRequest;
import vn.paytech.payment.io.payment.PaymentAuthorizeRequest;
import vn.paytech.payment.io.payment.PaymentAuthorizeResponse;
import vn.paytech.payment.outbox.napas.NapasPaymentOutboxData;
import vn.paytech.payment.service.facade.payment.PaymentAuthorizer;
import vn.paytech.payment.service.facade.payment.napas.authorize.NapasPaymentAuthorizer;
import vn.paytech.payment.service.facade.payment.napas.execute.NapasPaymentExecutor;
import vn.paytech.payment.service.facade.payment.napas.retriever.NapasPaymentRetriever;

@Service
@RequiredArgsConstructor
public class NapasPaymentManager implements PaymentAuthorizer {

	protected final NapasPaymentAuthorizer napasPaymentAuthorizer;
	protected final NapasPaymentExecutor napasPaymentExecutor;
	protected final NapasPaymentRetriever napasPaymentRetriever;

	@Override
	public PaymentAuthorizeResponse authorize(PaymentAuthorizeRequest request) throws Exception {
		return napasPaymentAuthorizer.authorize(request);
	}

	public String approve(NapasIpnRequest ipnRequest) throws Exception {
		return napasPaymentExecutor.execute(ipnRequest);
	}

	public void retrieve(NapasPaymentOutboxData outboxData) throws Exception {
		napasPaymentRetriever.retrieve(outboxData);
	}

}
