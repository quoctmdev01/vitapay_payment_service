package vn.paytech.payment.service.facade.refund.validator;

import vn.paytech.payment.service.facade.refund.valueobj.TransactionAggregateData;

public interface RefundValidatorConfig {

	void validate(TransactionAggregateData transactionAggregateData);

}
