package vn.paytech.payment.service.facade.fee.io;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import vn.paytech.payment.common.JConstants.Method;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CalculateFeeData {
	
	private Method method;
	private long amount;
	private long paymentAmount;
	private long discount;
	private long userFee;
	private long merchantFee;
	
}
