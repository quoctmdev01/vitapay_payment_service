package vn.paytech.payment.service.facade.payment.zalopay;

import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import vn.paytech.payment.io.payment.PaymentAuthorizeResponse;
import vn.paytech.payment.io.payment.PaymentAuthorizeRequest;
import vn.paytech.payment.outbox.zalopay.ZaloPayPaymentOutboxData;
import vn.paytech.payment.service.facade.payment.PaymentAuthorizer;
import vn.paytech.payment.service.facade.payment.zalopay.authorize.ZaloPayPaymentAuthorizer;
import vn.paytech.payment.service.facade.payment.zalopay.execute.ZaloPayPaymentExecutor;
import vn.paytech.payment.service.facade.payment.zalopay.execute.io.ZaloPayIpnRequest;
import vn.paytech.payment.service.facade.payment.zalopay.execute.io.ZaloPayIpnResponse;
import vn.paytech.payment.service.facade.payment.zalopay.execute.io.ZaloPayResultData;
import vn.paytech.payment.service.facade.payment.zalopay.retrieve.ZaloPayPaymentRetriever;

@Service
@RequiredArgsConstructor
public class ZaloPayPaymentManager implements PaymentAuthorizer {

	protected final ZaloPayPaymentAuthorizer zaloPayPaymentAuthorizer;
	protected final ZaloPayPaymentExecutor zaloPayPaymentExecutor;
	protected final ZaloPayPaymentRetriever zaloPayPaymentRetriever;

	@Override
	public PaymentAuthorizeResponse authorize(PaymentAuthorizeRequest request) throws Exception {
		return zaloPayPaymentAuthorizer.authorize(request);
	}

	public String result(ZaloPayResultData resultData) throws Exception {
		return zaloPayPaymentExecutor.result(resultData);
	}

	public ZaloPayIpnResponse approve(String id, ZaloPayIpnRequest ipnRequest) throws Exception {
		return zaloPayPaymentExecutor.approve(id, ipnRequest);
	}

	public void retrieve(ZaloPayPaymentOutboxData outboxData) throws Exception {
		zaloPayPaymentRetriever.retrieve(outboxData);
	}

}
