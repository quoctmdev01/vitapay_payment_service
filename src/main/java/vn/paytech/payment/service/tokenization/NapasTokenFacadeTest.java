package vn.paytech.payment.service.tokenization;

import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

import vn.paytech.payment.common.ChannelConstants.AuthenticatedChannel;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JConstants.TokenType;
import vn.paytech.payment.entity.CardToken;
import vn.paytech.payment.exception.RestException;

@Primary
@Service
public class NapasTokenFacadeTest extends NapasTokenFacade {

	protected TokenType getTokenType() {
		return TokenType.DOMESTIC_CARD_TOKEN;
	};

	@Override
	protected void preDeleteToken(CardToken cardToken, AuthenticatedChannel authenticatedChannel) {
		switch (cardToken.getCustomerId()) {
		case "13201":
			throw new RestException(CommonCode.SYSTEM_ERROR);
		default:
			break;
		}
	}

}
