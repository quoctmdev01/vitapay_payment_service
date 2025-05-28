package vn.paytech.payment.service.tokenization;

import java.util.Collections;
import java.util.Date;
import java.util.List;

import javax.validation.Validator;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import vn.paytech.payment.channel.CoreChannel;
import vn.paytech.payment.channel.CoreChannelFactory;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JCode.ProviderCode;
import vn.paytech.payment.common.JConstants.CardTokenStatus;
import vn.paytech.payment.common.JConstants.TokenType;
import vn.paytech.payment.entity.CardToken;
import vn.paytech.payment.entity.Order;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.io.token.DetailTokenRequest;
import vn.paytech.payment.io.token.RetrieveTokenRequest;
import vn.paytech.payment.io.token.SavedTokenVO;
import vn.paytech.payment.security.OrderRequestAuthenticatorService;
import vn.paytech.payment.service.CardTokenService;
import vn.paytech.payment.service.OrderService;
import vn.paytech.payment.service.command.Commands;
import vn.paytech.payment.service.command.NamedCommand;
import vn.paytech.payment.service.command.executor.service.CommandExecutorService;

@Service
public abstract class TokenFacade {

	private static final Logger logger = LoggerFactory.getLogger(TokenFacade.class);

	@Autowired
	protected OrderService orderService;

	@Autowired
	protected CardTokenService cardTokenService;

	@Autowired
	protected OrderRequestAuthenticatorService orderRequestAuthenticatorService;

	@Autowired
	protected CommandExecutorService commandExecutorService;
	
	@Autowired
	protected Validator validator;

	@Autowired
	protected CoreChannelFactory coreChannelFactory;

	// ------------------ RETRIEVE ------------------

	/**
	 * Lấy danh sách token đã lưu (web view)
	 */
	public List<SavedTokenVO> getSavedToken(String orderId, String orderKey) {
		// @formatter:off
		Order order = orderService.findById(orderId);
		orderRequestAuthenticatorService.validateRequest(order, orderKey);
		CoreChannel coreChannel = coreChannelFactory.createCoreChannel(order.getChannel());
		RetrieveTokenRequest retrieveTokenRequest = RetrieveTokenRequest.builder()
				.payerId(order.getPayerId())
				.providerCode(order.getProviderCode())
				.tokenType(getTokenType())
				.build();
		return coreChannel.getConfig().isDomesticCardTokenDisplay() && coreChannel.getConfig().isDomesticCardToken() && validator.validate(retrieveTokenRequest).isEmpty()
				? getSavedToken(retrieveTokenRequest, coreChannel) : Collections.emptyList();
		// @formatter:on
	}

	/**
	 * Lấy danh sách token đã lưu (merchant)
	 */
	public List<SavedTokenVO> getSavedToken(RetrieveTokenRequest retrieveTokenRequest, CoreChannel coreChannel) {
		// @formatter:off
		return cardTokenService.findSavedToken(
				retrieveTokenRequest.getPayerId(),
				getAuthorizationId(retrieveTokenRequest, coreChannel), 
				coreChannel.getConfig().getChannel(),
				getTokenType(), 
				CardTokenStatus.LINKED
		);
		// @formatter:on
	}

	/**
	 * Retrieve Token by Payment Id
	 */
	public SavedTokenVO getSavedTokenByPaymentId(String paymentId, CoreChannel coreChannel) {
		CardToken cardToken = cardTokenService
				.findCardToken(null, paymentId, null, coreChannel.getConfig().getChannel(), getTokenType(), null)
				.orElseThrow(() -> new RestException(CommonCode.NOT_FOUND, "Không tìm thấy token."));
		switch (cardToken.getStatus()) {
		case LINKED:
			break;
		case CREATED:
			throw new RestException(ProviderCode.PROVIDER_CONNECT_TIMEOUT, "Đang xử lý token, hãy thử lại sau.");
		default:
			throw new RestException(CommonCode.NOT_FOUND, "Không tìm thấy token.");
		}
		return new SavedTokenVO(cardToken);
	}

	public SavedTokenVO getTokenDetail(DetailTokenRequest request) {
		Order order = orderService.findById(request.getOrderId());
		orderRequestAuthenticatorService.validateRequest(order, request.getOrderKey());
		CoreChannel coreChannel = coreChannelFactory.createCoreChannel(order.getChannel());
		CardToken cardToken = cardTokenService
				.findCardToken(coreChannel.getAuthenticator().decrypt(request.getToken()), null, order.getPayerId(), coreChannel.getConfig().getChannel(), null, CardTokenStatus.LINKED)
				.orElseThrow(() -> new RestException(CommonCode.NOT_FOUND, "Không tìm thấy token."));
		return new SavedTokenVO(cardToken);
	}
	
	// ------------------- DELETE -------------------

	/**
	 * Luồng hủy token của merchant
	 */
	public void deleteToken(String merchantToken, CoreChannel coreChannel) throws Exception {
		CardToken cardToken = cardTokenService
				.findCardToken(coreChannel.getAuthenticator().decrypt(merchantToken), null, null,
						coreChannel.getConfig().getChannel(), getTokenType(), CardTokenStatus.LINKED)
				.orElseThrow(() -> new RestException(CommonCode.NOT_FOUND, "Không tìm thấy token."));
		deleteToken(cardToken, coreChannel);
	}

	/**
	 * Luồng hủy token của webview
	 */
	public void deleteToken(String orderId, String orderKey, String tokenId) throws Exception {
		Order order = orderService.findById(orderId);
		orderRequestAuthenticatorService.validateRequest(order, orderKey);
		CoreChannel coreChannel = coreChannelFactory.createCoreChannel(order.getChannel());
		CardToken cardToken = cardTokenService
				.findCardToken(tokenId, null, order.getPayerId(), coreChannel.getConfig().getChannel(), getTokenType(),
						CardTokenStatus.LINKED)
				.orElseThrow(() -> new RestException(CommonCode.NOT_FOUND, "Không tìm thấy token."));
		deleteToken(cardToken, coreChannel);
	}

	/**
	 * Hàm hủy token chính
	 */
	public void deleteToken(CardToken cardToken, CoreChannel coreChannel) throws Exception {
		commandExecutorService.transactional().execute(doUpdateCardTokenStatus(cardToken, CardTokenStatus.INACTIVE));
	}

	// ------------------- UTILS -------------------

	/**
	 * Cập nhật status cho CardToken
	 */
	protected NamedCommand<Void> doUpdateCardTokenStatus(CardToken cardToken, CardTokenStatus status) {
		// @formatter:off
		return Commands.withName("Update CardToken[" + cardToken.getId() + "] status -> " + status.name()).command(() -> {
			cardToken.setUpdateDate(new Date());
			if (cardTokenService.updateCardTokenStatus(cardToken.getId(), status, cardToken.getStatus(), cardToken.getUpdateDate()) != 1) {
				logger.error("Update CardToken status failed. Id : {}, Current Status : {}, Incoming Status : {}", cardToken.getId(), cardToken.getStatus(), status.name());
				throw new RestException(CommonCode.SYSTEM_ERROR);
			}
			cardToken.setStatus(status);
			return null;
		});
		// @formatter:on
	}

	// ------------------- EXTEND -------------------

	/**
	 * Sử dụng để routing token với nhiều tài khoản kết nối
	 */
	protected String getAuthorizationId(RetrieveTokenRequest retrieveTokenRequest, CoreChannel authenticatedChannel) {
		return null;
	}

	protected TokenType getTokenType() {
		return this.getClass().getAnnotation(TokenFacadeHandler.class).value();
	}

}
