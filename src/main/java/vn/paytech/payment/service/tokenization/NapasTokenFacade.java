package vn.paytech.payment.service.tokenization;

import java.util.Optional;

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
		return napasRoutingService
				.findNapasRouting(authenticatedChannel.name(),
						Optional.ofNullable(retrieveTokenRequest.getProviderCode()).orElseThrow(
								() -> new RestException(CommonCode.REQUEST_INVALID, "providerCode is required.")))
				.orElseThrow(() -> new RestException(CommonCode.FEATURE_NOT_AVAILABLE)).getName();
	}

	protected TokenType getTokenType() {
		return TokenType.DOMESTIC_CARD_TOKEN;
	};

}
