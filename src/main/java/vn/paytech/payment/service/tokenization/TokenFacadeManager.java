package vn.paytech.payment.service.tokenization;

import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import javax.annotation.PostConstruct;

import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JConstants.TokenType;
import vn.paytech.payment.exception.RestException;

@Component
@RequiredArgsConstructor
public class TokenFacadeManager {

	protected final ApplicationContext applicationContext;

	protected Map<TokenType, TokenFacade> tokenFacades;

	@PostConstruct
	void init() {
		// @formatter:off
		tokenFacades = applicationContext.getBeansOfType(TokenFacade.class).values().stream()
				.filter(p -> p.getClass().isAnnotationPresent(TokenFacadeHandler.class))
				.collect(Collectors.toMap(p -> p.getClass().getAnnotation(TokenFacadeHandler.class).value(), Function.identity()));
		// @formatter:on
	}

	public TokenFacade getTokenFacade(TokenType tokenType) {
		// @formatter:off
		return Optional.of(tokenType)
				.map(tokenFacades::get)
				.orElseThrow(() -> new RestException(CommonCode.FEATURE_NOT_AVAILABLE, "Phương thức thanh toán đang được bảo trì hoặc không hỗ trợ, vui lòng thử lại sau."));
		// @formatter:on
	}
	
	public Map<TokenType, TokenFacade> getTokenFacades() {
		return tokenFacades;
	}
	
}
