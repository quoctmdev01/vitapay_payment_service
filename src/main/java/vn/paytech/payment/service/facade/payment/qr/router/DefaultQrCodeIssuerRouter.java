package vn.paytech.payment.service.facade.payment.qr.router;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import vn.paytech.payment.entity.Order;

@Component
public class DefaultQrCodeIssuerRouter implements QrCodeIssuerRouter {

	@Value("${payment.va.issuer.default:}")
	private String defaultIssuer;

	@Override
	public String getIssuerId(Order order) {
		return getDefaultIssuer();
	}

	protected String getDefaultIssuer() {
		return defaultIssuer;
	}

}
