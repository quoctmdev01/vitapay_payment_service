package vn.paytech.payment.security.channel;

import org.springframework.stereotype.Component;

import vn.paytech.payment.common.ChannelConstants.AuthenticatedChannel;

@Component
public class NineplusAuthenticator extends CommonChannelAuthenticator {

	@Override
	protected AuthenticatedChannel getChannel() {
		return AuthenticatedChannel.NINEPLUS;
	}

}
