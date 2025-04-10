package vn.paytech.payment.service.tokenization;

import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import vn.paytech.payment.channel.CoreChannel;
import vn.paytech.payment.common.JConstants.BankIssue;
import vn.paytech.payment.common.JConstants.TokenType;
import vn.paytech.payment.io.token.RetrieveTokenRequest;

@Service
@RequiredArgsConstructor
@TokenFacadeHandler(TokenType.INTERNATIONAL_CARD_TOKEN)
public class InternationCardTokenFacade extends TokenFacade {

	@Override
	protected String getAuthorizationId(RetrieveTokenRequest retrieveTokenRequest, CoreChannel coreChannel) {
		return BankIssue.FPT_PAY.name();
	}

}
