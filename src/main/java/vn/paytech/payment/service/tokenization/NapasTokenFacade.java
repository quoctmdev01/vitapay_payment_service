package vn.paytech.payment.service.tokenization;

import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import vn.paytech.payment.common.ChannelConstants.AuthenticatedChannel;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JConstants.TokenType;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.io.token.RetrieveTokenRequest;
import vn.paytech.payment.service.InMemoryNapasRoutingService;

@Service
@RequiredArgsConstructor
public class NapasTokenFacade extends TokenFacade {

	private final InMemoryNapasRoutingService napasRoutingService;

	@Override
	protected String getAuthorizationId(RetrieveTokenRequest retrieveTokenRequest,
			AuthenticatedChannel authenticatedChannel) {
		return napasRoutingService.findNapasRouting(authenticatedChannel.name(), retrieveTokenRequest.getProviderCode())
				.orElseThrow(() -> new RestException(CommonCode.REQUEST_INVALID)).getName();
	}

	protected TokenType getTokenType() {
		return TokenType.DOMESTIC_CARD_TOKEN;
	};

}
