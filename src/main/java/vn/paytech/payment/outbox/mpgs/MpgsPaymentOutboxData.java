package vn.paytech.payment.outbox.mpgs;

import lombok.AllArgsConstructor;
import lombok.Data;
import vn.paytech.payment.io.mpgs.MpgsAuthenticationScheme;

@Data
@AllArgsConstructor
public class MpgsPaymentOutboxData {

	private String id;
	
	private MpgsAuthenticationScheme authenticationScheme;
	
}
