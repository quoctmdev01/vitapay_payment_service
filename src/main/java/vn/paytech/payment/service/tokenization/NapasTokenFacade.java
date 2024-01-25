package vn.paytech.payment.service.tokenization;

import org.springframework.stereotype.Service;

import vn.paytech.payment.common.JConstants.TokenType;

@Service
public class NapasTokenFacade extends TokenFacade {

	protected TokenType getTokenType() {
		return TokenType.DOMESTIC_CARD_TOKEN;
	};
	
}
