package vn.paytech.payment.io.emoney;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RevertDeposit {

	private String accountId;

	private String transactionId;

	private String requestRevertId;

	private String mappingId;

	private long amount;

	private long amountRevert;

	private long totalAmount;

	private long totalRevert;

	private String status;

	private String message;

	private String reason;

}
