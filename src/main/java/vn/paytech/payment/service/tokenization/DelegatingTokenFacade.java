package vn.paytech.payment.service.tokenization;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import vn.paytech.payment.channel.CoreChannel;
import vn.paytech.payment.common.JConstants.TokenType;
import vn.paytech.payment.io.token.RetrieveTokenRequest;
import vn.paytech.payment.io.token.SavedTokenVO;

@TokenFacadeHandler(TokenType.ALL)
@RequiredArgsConstructor
@Service
public class DelegatingTokenFacade extends TokenFacade {

	@Autowired
	@Lazy
	protected TokenFacadeManager tokenFacadeManager;

	@Override
	public List<SavedTokenVO> getSavedToken(String orderId, String orderKey) {
		return tokenFacadeManager.getTokenFacades().values().stream()
				.filter(t -> t.getTokenType() != TokenType.ALL)
				.map(tokenFacade -> tokenFacade.getSavedToken(orderId, orderKey)).flatMap(List::stream)
				.collect(Collectors.toList());
	}

	@Override
	public List<SavedTokenVO> getSavedToken(RetrieveTokenRequest retrieveTokenRequest, CoreChannel coreChannel) {
		return tokenFacadeManager.getTokenFacades().values().stream()
				.filter(t -> t.getTokenType() != TokenType.ALL)
				.map(tokenFacade -> tokenFacade.getSavedToken(retrieveTokenRequest, coreChannel)).flatMap(List::stream)
				.collect(Collectors.toList());
	}
}
