package vn.paytech.payment.outbox.zalopay;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ZaloPayPaymentOutboxData {

	private String id;
	
}
