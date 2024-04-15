package vn.paytech.payment.service.facade.payment.mpgs.util;

import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import vn.paytech.payment.common.ChannelConstants.AuthenticatedChannel;
import vn.paytech.payment.security.ChannelAuthenticatorService;
import vn.paytech.payment.service.facade.payment.mpgs.util.io.MpgsSecureData;

@Component
@RequiredArgsConstructor
public class MpgsSecurityUtil {

	protected final ChannelAuthenticatorService authenticatorService;

	public String decrypt(String encryptedData, AuthenticatedChannel authenticatedChannel) throws Exception {
		return authenticatorService.decrypt(encryptedData, authenticatedChannel);
	}
	
	public boolean isVerify(MpgsSecureData secureData, String signature) throws Exception {
		return authenticatorService.isVerify(getSignatureRawData(secureData), signature, secureData.getAuthenticatedChannel());
	}

	public String generateSignature(MpgsSecureData secureData) throws Exception {
		return authenticatorService.generateSignature(getSignatureRawData(secureData), secureData.getAuthenticatedChannel());
	}

	public String getSignatureRawData(MpgsSecureData secureData) throws Exception {
		return secureData.getPaymentId() + secureData.getAuthenticationScheme().name() + secureData.getAuthenticatedChannel().name();
	}

}
