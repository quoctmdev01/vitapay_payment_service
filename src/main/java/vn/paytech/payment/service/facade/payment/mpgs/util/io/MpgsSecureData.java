package vn.paytech.payment.service.facade.payment.mpgs.util.io;

import lombok.Builder;
import lombok.Data;
import vn.paytech.payment.io.mpgs.MpgsAuthenticationScheme;

@Data
@Builder
public class MpgsSecureData {
	
	private String paymentId;
	private MpgsAuthenticationScheme authenticationScheme;
	private String channel;
	
}
