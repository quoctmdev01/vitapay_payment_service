package vn.paytech.payment.service.facade.refund.valueobj;

import java.util.Map;

import lombok.AllArgsConstructor;
import lombok.Getter;
import vn.paytech.payment.common.JConstants.TransactionStatus;

@Getter
@AllArgsConstructor
public class TransactionAggregateData {

	private final Map<TransactionStatus, Long> datas;
	private final long totalCount;

}
