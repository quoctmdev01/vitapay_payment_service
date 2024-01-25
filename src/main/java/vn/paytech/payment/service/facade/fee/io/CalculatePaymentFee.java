package vn.paytech.payment.service.facade.fee.io;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CalculatePaymentFee {
	
	private long amount;
	private long paymentAmount;
	private long discount;
	private long userFee;
	private long merchantFee;
	
}
