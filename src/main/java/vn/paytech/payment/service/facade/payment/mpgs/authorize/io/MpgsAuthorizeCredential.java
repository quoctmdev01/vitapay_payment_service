package vn.paytech.payment.service.facade.payment.mpgs.authorize.io;

import lombok.Builder;
import lombok.Data;
import vn.paytech.payment.io.mpgs.MpgsAuthenticationScheme;

@Data
@Builder
public class MpgsAuthorizeCredential {

	private String credential;
	private MpgsAuthenticationScheme authenticationScheme;
	private boolean requireCsc;

}
