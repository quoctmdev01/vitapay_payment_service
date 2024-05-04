package vn.paytech.payment.service.facade.payment.mpgs.connect.io;

import lombok.Builder;
import lombok.Data;
import vn.paytech.payment.io.mpgs.MpgsAuthenticationScheme;

@Data
@Builder
public class MpgsApprovePaymentCredential {

	private String credential;
	private String cardSecurityCode;
	private MpgsAuthenticationScheme mpgsAuthenticationScheme;
	
}
