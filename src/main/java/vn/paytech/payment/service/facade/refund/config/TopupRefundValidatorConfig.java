package vn.paytech.payment.service.facade.refund.config;

import org.springframework.stereotype.Component;

import vn.paytech.payment.common.JConstants.TransactionStatus;
import vn.paytech.payment.entity.Order;
import vn.paytech.payment.entity.Transaction;
import vn.paytech.payment.service.facade.refund.valueobj.RefundRequest;
import vn.paytech.payment.service.facade.refund.valueobj.TransactionAggregateData;
import vn.paytech.payment.utils.AssertUtil;

/**
 * Extended Common Config + Không cho phép hoàn hủy khi có hóa đơn APPROVED
 */
@Component
public class TopupRefundValidatorConfig extends CommonRefundValidatorConfig {

	@Override
	protected void validate(TransactionAggregateData aggregateData, RefundRequest refundRequest, Order order,
			Transaction parentTransaction) {
		super.validate(aggregateData, refundRequest, order, parentTransaction);
		// @formatter:off
		AssertUtil.isTrue(
				aggregateData.getDatas().getOrDefault(TransactionStatus.APPROVED, 0l) == 0l,
				"Không hỗ trợ hủy hóa đơn khi có hóa đơn hoàn thành."
		);
		// @formatter:on
	}

}
