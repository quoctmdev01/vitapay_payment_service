package vn.paytech.payment.security.test;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

import vn.paytech.payment.common.ChannelConstants.AuthenticatedChannel;
import vn.paytech.payment.security.ChannelAuthenticatorService;

@ConditionalOnProperty(value = "napas.dev-mode", havingValue = "true")
@Primary
@Service
public class ChannelAuthenticatorServiceTest extends ChannelAuthenticatorService {

	@Override
	public boolean isVerify(String data, String signature, AuthenticatedChannel channel) {
		return true;
	}

	@Override
	public boolean isVerifyRequest(String data, String signature, AuthenticatedChannel channel) {
		return true;
	}

}
