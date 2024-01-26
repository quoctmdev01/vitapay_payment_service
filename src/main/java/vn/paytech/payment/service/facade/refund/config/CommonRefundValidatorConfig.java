package vn.paytech.payment.service.facade.refund.config;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JConstants.TransactionRefundType;
import vn.paytech.payment.common.JConstants.TransactionStatus;
import vn.paytech.payment.common.JConstants.TransactionType;
import vn.paytech.payment.entity.Order;
import vn.paytech.payment.entity.Transaction;
import vn.paytech.payment.service.TransactionService;
import vn.paytech.payment.service.facade.refund.valueobj.RefundRequest;
import vn.paytech.payment.service.facade.refund.valueobj.TransactionAggregateData;
import vn.paytech.payment.service.facade.refund.valueobj.TransactionAggregateProjection;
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
	public void validate(RefundRequest refundRequest, Order order, Transaction parentTransaction) {
		// @formatter:off
		AssertUtil.isTrue(
				TransactionStatus.valueOf(parentTransaction.getStatus()) == TransactionStatus.APPROVED, 
				CommonCode.REQUEST_INVALID,
				"Trạng thái của giao dịch thu tiền không hợp lệ."
		);
		AssertUtil.isTrue(
				!StringUtils.hasText(parentTransaction.getParentId()), 
				CommonCode.REQUEST_INVALID,
				"Giao dịch không phải là giao dịch thu tiền."
		);
		TransactionAggregateData aggregateData = getTransactionAggregateData(refundRequest, parentTransaction, order);
		validate(aggregateData, refundRequest, order, parentTransaction);
		// @formatter:on
	}

	protected void validate(TransactionAggregateData aggregateData, RefundRequest refundRequest, Order order,
			Transaction parentTransaction) {
		// @formatter:off
		AssertUtil.isTrue(
				aggregateData.getDatas().getOrDefault(TransactionStatus.PENDING, 0l) == 0l,
				"Không thể xử lý giao dịch hoàn tiền khi có hóa đơn PENDING."
		);
		AssertUtil.isTrue(
				refundRequest.getTransactionRefundType() != TransactionRefundType.REVERT || aggregateData.getTotalCount() == 1,
				"Không hỗ trợ hủy hóa đơn nhiều kỳ với refund type REVERT."
		);
		// @formatter:on
	}

	protected TransactionAggregateData getTransactionAggregateData(RefundRequest refundRequest,
			Transaction parentTransaction, Order order) {
		List<TransactionAggregateProjection> transactionAggregateProjections = transactionService
				.findTransactionAggregateProjection(parentTransaction.getRefId(), parentTransaction.getId(),
						TransactionType.PAYMENT, null, parentTransaction.getChannel());
		Map<TransactionStatus, Long> datas = new HashMap<>();
		int count = 0;
		for (TransactionAggregateProjection projection : transactionAggregateProjections) {
			datas.put(TransactionStatus.valueOf(projection.getStatus()), projection.getCount());
			count += projection.getCount();
		}
		return new TransactionAggregateData(datas, count);
	}

}
