package vn.paytech.payment.service.facade.payment.qr.router;

import java.util.Optional;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import vn.paytech.payment.common.JConstants.Status;
import vn.paytech.payment.entity.Order;
import vn.paytech.payment.service.IssuerRoutingService;

@Primary
@Component
@ConditionalOnProperty(value = "payment.va.issuer.strategy", havingValue = "EVN")
@RequiredArgsConstructor
public class EVNQrCodeIssuerRouter extends DefaultQrCodeIssuerRouter {

	protected final IssuerRoutingService issuerRoutingService;

	@Override
	public String getIssuerId(Order order) {
		// @formatter:off
		return Optional.ofNullable(order)
			.filter(o -> o.getProviderCode().equalsIgnoreCase("EVN"))
			.flatMap(o -> issuerRoutingService.findIssuerRouter(o.getCustomerId(), o.getProviderCode(), o.getChannel(), Status.ACTIVE))
			.orElse(getDefaultIssuer());
		// @formatter:on
	}

}
