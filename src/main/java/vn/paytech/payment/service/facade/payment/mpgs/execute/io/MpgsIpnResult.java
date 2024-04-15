package vn.paytech.payment.service.facade.payment.mpgs.execute.io;

import lombok.Builder;
import lombok.Data;
import vn.paytech.payment.io.mpgs.MpgsAuthenticationScheme;

@Data
@Builder
public class MpgsIpnResult {

	private String orderId;
	private String transactionId;
	private String result;
	private String gatewayRecommendation;
	private String signature;
	private String cardSecurityCode;
	private MpgsAuthenticationScheme authenticationScheme;
	
}
