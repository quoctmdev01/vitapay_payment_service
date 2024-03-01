package vn.paytech.payment.service.facade.refund.validator;

import org.springframework.stereotype.Component;

import vn.paytech.payment.common.JConstants.TransactionStatus;
import vn.paytech.payment.service.facade.refund.valueobj.TransactionAggregateData;
import vn.paytech.payment.utils.AssertUtil;

/**
 * Extended Common Config + Không cho phép hoàn hủy khi có hóa đơn APPROVED
 */
@Component
public class TopupRefundValidatorConfig extends CommonRefundValidatorConfig {

	@Override
	public void validate(TransactionAggregateData aggregateData) {
		super.validate(aggregateData);
		// @formatter:off
		AssertUtil.isTrue(
				aggregateData.getDatas().getOrDefault(TransactionStatus.APPROVED.name(), 0l) == 0l,
				"Không hỗ trợ hủy hóa đơn khi có hóa đơn hoàn thành."
		);
		// @formatter:on
	}

}
