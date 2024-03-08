package vn.paytech.payment.service.facade.refund.valueobj;

import java.util.Map;

import lombok.AllArgsConstructor;
import lombok.Getter;
import vn.paytech.payment.entity.Order;
import vn.paytech.payment.entity.Transaction;
import vn.paytech.payment.entity.TransactionRefundRequest;

@Getter
@AllArgsConstructor
public class TransactionAggregateData {

	private final TransactionRefundRequest transactionRefundRequest;
	private final Order order;
	private final Transaction parentTransaction;
	private final long refundAmount;
	private final Map<String, Long> datas;
	private final long totalCount;

}
