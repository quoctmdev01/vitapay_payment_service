package vn.paytech.payment.service.facade.payment.qr.router;

import vn.paytech.payment.entity.Order;

public interface QrCodeIssuerRouter {

	String getIssuerId(Order order);

}
