package vn.paytech.payment.service.facade.refund.config;

import vn.paytech.payment.entity.Order;
import vn.paytech.payment.entity.Transaction;
import vn.paytech.payment.service.facade.refund.valueobj.RefundRequest;

public interface RefundValidatorConfig {

	void validate(RefundRequest refundRequest, Order order, Transaction parentTransaction);

}
