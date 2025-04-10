package vn.paytech.payment.core.payment_method;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import vn.paytech.payment.common.JConstants.Method;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentMethod {

	private Method method;

	private String clientIp;
	private String deviceId;
	private String enviroment;
	
	private Card card;
	
	private String token;

}
