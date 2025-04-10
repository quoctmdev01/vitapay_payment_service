package vn.paytech.payment.core.payment_option;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PaymentOption {
	
	private boolean tokenization;
	private boolean autoRedirect;
	
}
