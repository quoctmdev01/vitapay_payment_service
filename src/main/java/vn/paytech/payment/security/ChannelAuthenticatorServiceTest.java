package vn.paytech.payment.security;

import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

import vn.paytech.payment.common.ChannelConstants.AuthenticatedChannel;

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
