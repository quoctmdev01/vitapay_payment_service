package vn.paytech.payment.service.facade.refund.validator;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JConstants.TransactionRefundType;
import vn.paytech.payment.common.JConstants.TransactionStatus;
import vn.paytech.payment.service.TransactionService;
import vn.paytech.payment.service.facade.refund.valueobj.TransactionAggregateData;
import vn.paytech.payment.utils.AssertUtil;

/**
 * Default : Cho phép hủy hóa đơn FAILED nhiều kỳ type REFUND_ONLY, APPROVED 1
 * kỳ
 */
@Component
public class CommonRefundValidatorConfig implements RefundValidatorConfig {

	@Autowired
	protected TransactionService transactionService;

	@Override
	public void validate(TransactionAggregateData aggregateData) {
		// @formatter:off
		AssertUtil.isTrue(
				TransactionStatus.valueOf(aggregateData.getParentTransaction().getStatus()) == TransactionStatus.APPROVED, 
				CommonCode.REQUEST_INVALID,
				"Trạng thái của giao dịch thu tiền không hợp lệ."
		);
		AssertUtil.isTrue(
				!StringUtils.hasText(aggregateData.getParentTransaction().getParentId()), 
				CommonCode.REQUEST_INVALID,
				"Giao dịch không phải là giao dịch thu tiền."
		);
		AssertUtil.isTrue(
				aggregateData.getDatas().getOrDefault(TransactionStatus.PENDING.name(), 0l) == 0l,
				"Không thể xử lý giao dịch hoàn tiền khi có hóa đơn PENDING."
		);
		AssertUtil.isTrue(
				! aggregateData.getTransactionRefundRequest().getRefundType().equals(TransactionRefundType.REVERT.name()) || aggregateData.getTotalCount() == 1,
				"Không hỗ trợ hủy hóa đơn nhiều kỳ với refund type REVERT."
		);
		// @formatter:on
	}

}
