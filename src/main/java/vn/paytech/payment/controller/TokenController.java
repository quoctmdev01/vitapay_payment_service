package vn.paytech.payment.controller;

import java.util.Set;
import java.util.stream.Collectors;

import javax.validation.ConstraintViolation;
import javax.validation.Validator;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import lombok.SneakyThrows;
import vn.paytech.payment.channel.CoreChannel;
import vn.paytech.payment.channel.CoreChannelFactory;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JConstants.TokenType;
import vn.paytech.payment.common.URI;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.io.token.DeleteTokenRequest;
import vn.paytech.payment.io.token.DetailTokenRequest;
import vn.paytech.payment.io.token.RetrieveTokenRequest;
import vn.paytech.payment.service.tokenization.TokenFacade;
import vn.paytech.payment.service.tokenization.TokenFacadeManager;
import vn.paytech.payment.utils.AssertUtil;

@RestController
@RequestMapping(value = URI.PAYMENT_SERVICE + URI.API + URI.V1 + "/token")
public class TokenController extends BaseController {

	@Autowired
	private CoreChannelFactory coreChannelFactory;

	@Autowired
	private TokenFacadeManager tokenFacadeManager;

	@Autowired
	private Validator validator;

	// @formatter:off
	@CrossOrigin(origins = "*")
	@GetMapping(value = "/retrieve")
	public ResponseEntity<?> retrieveTokens(
			@RequestParam(name = "orderId") String id,
			@RequestParam(name = "tokenType", defaultValue = "ALL") TokenType tokenType,
			@RequestHeader(name = "orderKey") String orderKey) throws Exception {
		return response(getTokenFacade(tokenType).getSavedToken(id, orderKey));
	}
	// @formatter:on

	// @formatter:off
	@PostMapping(value = "/retrieve")
	public ResponseEntity<?> retrieveTokens(
			@RequestHeader(name = "traceId", required = true) String traceId,
			@RequestHeader(name = "channel", required = true) String channel,
			@RequestHeader(name = "signature", required = true) String signature,
			@RequestBody String retrieveTokenRequestDto) throws Exception {
		RetrieveTokenRequest retrieveTokenRequest = validateRequest(retrieveTokenRequestDto, RetrieveTokenRequest.class);
		CoreChannel authenticatedChannel = coreChannelFactory.createCoreChannel(channel);
		AssertUtil.isTrue(
				authenticatedChannel.getAuthenticator().isVerifyRequest(retrieveTokenRequestDto, signature),
				CommonCode.SIGN_INVALID, 
				"Chữ ký không hợp lệ"
		);
		return response(getTokenFacade(retrieveTokenRequest.getTokenType()).getSavedToken(retrieveTokenRequest, authenticatedChannel));
	}
	
	@SneakyThrows
	@PostMapping(value = "/detail")
	public ResponseEntity<?> detailToken(@RequestBody String retrieveTokenRequestDto) {
		DetailTokenRequest request = validateRequest(retrieveTokenRequestDto, DetailTokenRequest.class);
		return response(getTokenFacade(TokenType.ALL).getTokenDetail(request));
	}
	// @formatter:on

	// @formatter:off
	@CrossOrigin(origins = "*")
	@DeleteMapping(value = "/{id}")
	public ResponseEntity<?> deleteToken(
			@PathVariable(name = "id") String id,
			@RequestHeader(name = "orderKey") String orderKey,
			@RequestParam(name = "orderId") String orderId, 
			@RequestParam(name = "tokenType") TokenType tokenType) throws Exception {
		getTokenFacade(tokenType).deleteToken(orderId, orderKey, id);
		return response(CommonCode.OK);
	}
	// @formatter:on

	// @formatter:off
	@DeleteMapping
	public ResponseEntity<?> deleteToken(
			@RequestHeader(name = "traceId", required = true) String traceId,
			@RequestHeader(name = "channel", required = true) String channel,
			@RequestHeader(name = "signature", required = true) String signature, 
			@RequestBody String deleteTokenRequestDto) throws Exception {
		DeleteTokenRequest deleteTokenRequest = validateRequest(deleteTokenRequestDto, DeleteTokenRequest.class);
		CoreChannel authenticatedChannel = coreChannelFactory.createCoreChannel(channel);
		AssertUtil.isTrue(
				authenticatedChannel.getAuthenticator().isVerifyRequest(deleteTokenRequestDto, signature),
				CommonCode.SIGN_INVALID, 
				"Chữ ký không hợp lệ"
		);
		getTokenFacade(deleteTokenRequest.getTokenType()).deleteToken(deleteTokenRequest.getToken(), authenticatedChannel);
		return response(CommonCode.OK);
	}
	// @formatter:on

	private TokenFacade getTokenFacade(TokenType tokenType) {
		return tokenFacadeManager.getTokenFacade(tokenType);
	}

	public <T> T validateRequest(String data, Class<T> valueType) {
		T request = null;
		try {
			request = mapper.readValue(data, valueType);
		} catch (Exception e) {
			throw new RestException(CommonCode.REQUEST_INVALID);
		}
		Set<ConstraintViolation<T>> violations = validator.validate(request);
		if (!violations.isEmpty()) {
			throw new RestException(CommonCode.REQUEST_INVALID,
					violations.stream().map(ConstraintViolation::getMessage).collect(Collectors.joining(", ")));
		}
		return request;
	}
}
