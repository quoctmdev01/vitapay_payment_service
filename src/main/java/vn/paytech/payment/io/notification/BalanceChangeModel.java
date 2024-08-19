package vn.paytech.payment.io.notification;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BalanceChangeModel {
	
	private String type;
	private BalanceChangeAction action;
	private TransactionVO transactionVO;
	private long amount;
	
}