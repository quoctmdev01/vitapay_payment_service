package vn.paytech.payment.service.facade.fee.io;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CalculateFeeData {
	
	private long amount;
	private long paymentAmount;
	private long discount;
	private long userFee;
	private long merchantFee;
	
}
