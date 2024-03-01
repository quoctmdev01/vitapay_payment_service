package vn.paytech.payment.service.facade.payment.qr;

import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import vn.paytech.payment.io.emoney.EmoneyIpnResponse;
import vn.paytech.payment.io.emoney.QRCodeEMoneyResponse;
import vn.paytech.payment.io.emoney.QRCodeRequest;
import vn.paytech.payment.io.emoney.QRCodeVAIPNRequest;
import vn.paytech.payment.service.facade.payment.qr.authorize.QrCodePaymentAuthorizer;
import vn.paytech.payment.service.facade.payment.qr.execute.QrCodePaymentExecutor;

@Service
@RequiredArgsConstructor
public class QrCodePaymentFacade {

	protected final QrCodePaymentAuthorizer qrCodePaymentAuthorizer;
	protected final QrCodePaymentExecutor qrCodePaymentExecutor;

	public EmoneyIpnResponse qrCodeVaIPN(QRCodeVAIPNRequest request) throws Exception {
		return qrCodePaymentExecutor.execute(request);
	}

	public QRCodeEMoneyResponse qrCodeRequest(String channel, QRCodeRequest request) throws Exception {
		return qrCodePaymentAuthorizer.authorize(request);
	}

}
