package vn.paytech.payment.service.facade.refund.validator;

import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import vn.paytech.payment.common.JCode.CommonCode;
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
		Set<String> statusSet = aggregateData.getDatas().keySet().stream().collect(Collectors.toSet());
		statusSet.remove(TransactionStatus.APPROVED.name());
		statusSet.remove(TransactionStatus.FAILED.name());
		AssertUtil.isTrue(
				statusSet.isEmpty(),
				CommonCode.REQUEST_INVALID,
				"Không thể xử lý yêu cầu hoàn tiền khi có hóa đơn trạng thái " + statusSet.stream().collect(Collectors.joining(", "))
		);
		// @formatter:on
	}

}
