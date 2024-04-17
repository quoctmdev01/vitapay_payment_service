package vn.paytech.payment.service.facade.payment.mpgs.authorize;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.web.util.UriUtils;

import lombok.RequiredArgsConstructor;
import vn.paytech.payment.channel.CoreChannel;
import vn.paytech.payment.channel.CoreChannelFactory;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JCode.OrderCode;
import vn.paytech.payment.common.JConstants;
import vn.paytech.payment.common.JConstants.BankIssue;
import vn.paytech.payment.common.JConstants.CardTokenStatus;
import vn.paytech.payment.common.JConstants.FeeType;
import vn.paytech.payment.common.JConstants.Method;
import vn.paytech.payment.common.JConstants.OrderStatus;
import vn.paytech.payment.common.JConstants.PaymentStatus;
import vn.paytech.payment.common.JConstants.PromotionStatus;
import vn.paytech.payment.common.JConstants.Status;
import vn.paytech.payment.common.JConstants.TokenType;
import vn.paytech.payment.common.JConstants.TransactionStatus;
import vn.paytech.payment.common.JConstants.TransactionType;
import vn.paytech.payment.common.JConstants.TransferType;
import vn.paytech.payment.entity.CardToken;
import vn.paytech.payment.entity.Merchant;
import vn.paytech.payment.entity.Order;
import vn.paytech.payment.entity.Payment;
import vn.paytech.payment.entity.Promotion;
import vn.paytech.payment.entity.Transaction;
import vn.paytech.payment.entity.User;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.io.TransactionBean;
import vn.paytech.payment.io.mpgs.AuthenticatePayerResponseDto;
import vn.paytech.payment.io.mpgs.MpgsAuthenticationScheme;
import vn.paytech.payment.io.payment.AuthorizeVO;
import vn.paytech.payment.io.payment.PaymentAuthorizeRequest;
import vn.paytech.payment.io.promotion.PromotionVO;
import vn.paytech.payment.io.vitapay.OrderVO;
import vn.paytech.payment.security.OrderRequestAuthenticatorService;
import vn.paytech.payment.service.CardTokenService;
import vn.paytech.payment.service.CommandExecutorService;
import vn.paytech.payment.service.MerchantService;
import vn.paytech.payment.service.OrderService;
import vn.paytech.payment.service.PaymentService;
import vn.paytech.payment.service.PromotionService;
import vn.paytech.payment.service.UserService;
import vn.paytech.payment.service.command.Command;
import vn.paytech.payment.service.command.NamedCommand;
import vn.paytech.payment.service.command.PaymentCommander;
import vn.paytech.payment.service.facade.fee.PaymentFeeFacade;
import vn.paytech.payment.service.facade.fee.io.CalculateFeeData;
import vn.paytech.payment.service.facade.payment.PaymentAuthorizer;
import vn.paytech.payment.service.facade.payment.mpgs.authorize.io.MpgsAuthorizeCredential;
import vn.paytech.payment.service.facade.payment.mpgs.connect.MpgsConnect;
import vn.paytech.payment.service.facade.payment.mpgs.util.MpgsSecurityUtil;
import vn.paytech.payment.service.facade.payment.mpgs.util.io.MpgsSecureData;
import vn.paytech.payment.service.promotion.CorePromotion;
import vn.paytech.payment.utils.AssertUtil;
import vn.paytech.payment.utils.CommonUtils;

@Component
@RequiredArgsConstructor
public class MpgsPaymentAuthorizer implements PaymentAuthorizer {

	private static final Logger logger = LoggerFactory.getLogger(MpgsPaymentAuthorizer.class);

	protected final OrderService orderService;
	protected final PaymentService paymentService;
	protected final UserService userService;
	protected final MerchantService merchantService;
	protected final CardTokenService cardTokenService;
	protected final PromotionService promotionService;
	protected final PaymentFeeFacade paymentFeeFacade;
	protected final OrderRequestAuthenticatorService orderRequestAuthenticatorService;
	protected final PaymentCommander paymentCommander;
	protected final CommandExecutorService commandExecutorService;
	protected final RedisTemplate<String, String> redisTemplate;
	protected final MpgsConnect mpgsConnect;
	protected final CoreChannelFactory coreChannelFactory;

	@Value("${web-order.v1.url}")
	protected String webUrl;

	@Value("${mpgs.tokenization.enable:false}")
	protected boolean enableMpgsTokenization;

	@Value("${mpgs.csc.require:true}")
	protected boolean requireCsc;

	@Value("${mpgs.subMerchant.enable:false}")
	protected boolean enableMpgsSubMerchant;

	// ------------------ INPUT ------------------

	@Override
	public AuthorizeVO authorize(PaymentAuthorizeRequest authorizeRequest) throws Exception {
		return StringUtils.hasText(authorizeRequest.getToken()) ? tokenAuthorize(authorizeRequest)
				: cardAuthorize(authorizeRequest);
	}

	// ------------------ CLASSIFY ------------------

	protected AuthorizeVO cardAuthorize(PaymentAuthorizeRequest authorizeRequest) throws Exception {
		Order order = null;
		CoreChannel coreChannel = null;
		CardToken cardToken = new CardToken();

		// @formatter:off
		AssertUtil.isTrue(
				StringUtils.hasText(authorizeRequest.getSessionId()), 
				CommonCode.REQUEST_INVALID, 
				"Yêu cầu thanh toán không hợp lệ."
		);
		// @formatter:on

		order = orderService.findById(authorizeRequest.getOrderId());
		orderRequestAuthenticatorService.validateRequest(order, authorizeRequest.getOrderKey());
		coreChannel = coreChannelFactory.createCoreChannel(order.getChannel());

		Date date = new Date();
		cardToken.setCustomerId(order.getPayerId());
		cardToken.setAuthorizationId(BankIssue.MPGS.name());
		cardToken.setRefId(authorizeRequest.getSessionId());
		cardToken.setChannel(order.getChannel());
		cardToken.setBankCode(JConstants.MPGS);
		cardToken.setBankIssue(BankIssue.MPGS.name());
		cardToken.setTokenType(TokenType.INTERNATIONAL_CARD_TOKEN);
		cardToken.setStatus(CardTokenStatus.CREATED);
		cardToken.setCreateDate(date);
		cardToken.setUpdateDate(date);

		commandExecutorService.transactionalExecute(doPersistCardToken(cardToken));

		MpgsAuthorizeCredential mpgsAuthorizeCredential = MpgsAuthorizeCredential.builder()
				.credential(authorizeRequest.getSessionId()).authenticationScheme(MpgsAuthenticationScheme.SESSION)
				.requireCsc(false).build();

		AuthorizeVO authorizeVO = execute(order, cardToken, coreChannel, mpgsAuthorizeCredential);

		commandExecutorService.transactionalExecute(doPersistCardToken(cardToken));

		return authorizeVO;
	}

	protected AuthorizeVO tokenAuthorize(PaymentAuthorizeRequest authorizeRequest) throws Exception {
		// @formatter:off
		AssertUtil.isTrue(
				enableMpgsTokenization, 
				CommonCode.FEATURE_NOT_AVAILABLE, 
				"Phương thức thanh toán không hỗ trợ token."
		);
		// @formatter:on

		Order order = null;
		CardToken cardToken = null;
		CoreChannel coreChannel = null;

		order = orderService.findById(authorizeRequest.getOrderId());
		orderRequestAuthenticatorService.validateRequest(order, authorizeRequest.getOrderKey());
		coreChannel = coreChannelFactory.createCoreChannel(order.getChannel());
		cardToken = cardTokenService.findById(coreChannel.getAuthenticator().decrypt(authorizeRequest.getToken()))
				.orElseThrow(() -> new RestException(CommonCode.SYSTEM_ERROR, "Không tìm thấy token."));

		// @formatter:off
		AssertUtil.isTrue(
				cardToken.getCustomerId().equals(order.getPayerId()), 
				CommonCode.REQUEST_INVALID, 
				"Token payer id không hợp lệ."
		);
		AssertUtil.isTrue(
				cardToken.getTokenType() == TokenType.INTERNATIONAL_CARD_TOKEN && cardToken.getBankIssue().equals(BankIssue.MPGS.name()), 
				CommonCode.REQUEST_INVALID, 
				"Loại token không hợp lệ."
		);
		AssertUtil.isTrue(
				cardToken.getStatus() == CardTokenStatus.LINKED, 
				CommonCode.REQUEST_INVALID, 
				"Trạng thái Token không hợp lệ."
		);
		// @formatter:on

		MpgsAuthorizeCredential mpgsAuthorizeCredential = MpgsAuthorizeCredential.builder()
				.credential(coreChannel.getAuthenticator().decrypt(cardToken.getToken()))
				.authenticationScheme(MpgsAuthenticationScheme.TOKEN).requireCsc(requireCsc).build();

		return execute(order, cardToken, coreChannel, mpgsAuthorizeCredential);
	}

	// ------------------ MAIN EXECUTE ------------------

	public AuthorizeVO execute(Order order, CardToken cardToken, CoreChannel coreChannel,
			MpgsAuthorizeCredential authorizeCredential) throws Exception {
		logger.info("[MPGS] Authorize Request : Order[{}] - Channel[{}] - AuthenticationScheme[{}]", order.getId(),
				coreChannel.getConfig().getChannel(), authorizeCredential.getAuthenticationScheme());
		// @formatter:off - Define
		Transaction parentTransaction = new Transaction();
		Payment payment = new Payment();
		User mpgsAccount = null;
		Merchant merchant = null;
		Long discountAmount = 0l;
		CorePromotion corePromotion = null;
		List<PromotionVO> promotionVOs = null;
		CalculateFeeData calculatePaymentFee = null;
		// @formatter:on

		// @formatter:off - Validate
		AssertUtil.isTrue(
				OrderStatus.valueOf(order.getStatus()) == OrderStatus.CREATED,
				OrderCode.ORDER_STATUS_INVALID
		);
		// @formatter:on

		// @formatter:off - Init
		mpgsAccount = userService.findByUserName(JConstants.MPGS.toLowerCase()).orElseThrow(() -> new RestException(CommonCode.SYSTEM_ERROR));
		merchant = enableMpgsSubMerchant ? merchantService.findMerchant(null, coreChannel.getConfig().getChannel(), Status.ACTIVE).orElseThrow(() -> new RestException(CommonCode.SYSTEM_ERROR, "Không tìm thấy thông tin merchant.")) : null;
		corePromotion = coreChannel.getCorePromotion();
		OrderVO orderVO = new OrderVO();
		BeanUtils.copyProperties(order, orderVO);
		corePromotion.setBean(new TransactionBean(orderVO));
		promotionVOs = promotionService.findPromotions(order, PromotionStatus.LOCKED).stream().map(Promotion::getVO).collect(Collectors.toList());
		corePromotion.setPromotions(promotionVOs);
		corePromotion.getBean().setPromotions(promotionVOs);
		discountAmount = promotionVOs.stream().mapToLong(PromotionVO::getAmount).sum();
		calculatePaymentFee = paymentFeeFacade.calculateFee(order.getAmount(), discountAmount, Method.INTERNATIONAL_CARD.name(), order.getChannel());

		// Transaction
		Date date = new Date();
		parentTransaction.setFromUserId(mpgsAccount.getId());
		parentTransaction.setStatus(TransactionStatus.CREATED);
		parentTransaction.setToUserId(JConstants.PAYTECH_USER_ID);
		parentTransaction.setAmount(order.getAmount());
		parentTransaction.setFee(0l);
		parentTransaction.setDiscount(discountAmount);
		parentTransaction.setType(TransactionType.PAYMENT.name());
		parentTransaction.setMethod(Method.INTERNATIONAL_CARD.name());
		parentTransaction.setBankCode(cardToken.getBankCode());
		parentTransaction.setTransferType(TransferType.INSTANT.name());
		parentTransaction.setChannel(order.getChannel());
		parentTransaction.setRefId(order.getId());
		parentTransaction.setCreateDate(date);
		parentTransaction.setUpdateDate(date);
		parentTransaction.setVerifyCount(0);
		parentTransaction.setFee(calculatePaymentFee.getUserFee());
		parentTransaction.setFeeType(calculatePaymentFee.getUserFee() > 0 ? FeeType.SENDER.name() : FeeType.FREE.name());

		// Merchant Fee Transaction
		Transaction merchantFeeTransaction = createMerchantFeeTransaction(order, parentTransaction, calculatePaymentFee.getMerchantFee());

		// Payment
		payment.setOrderId(order.getId());
		payment.setRefId(CommonUtils.getNumericUUID());
		payment.setAmount(calculatePaymentFee.getPaymentAmount());
		payment.setStatus(PaymentStatus.CREATED);
		payment.setType(TransactionType.PAYMENT.name());
		payment.setBankCode(parentTransaction.getBankCode());
		payment.setMethod(parentTransaction.getMethod());
		payment.setAuthorizationId(cardToken.getId());
		payment.setPayerId(order.getPayerId());
		payment.setPayerName(order.getPayerName());
		payment.setPayerEmail(order.getPayerEmail());
		payment.setCreateDate(date);
		payment.setUpdateDate(date);
		// @formatter:on

		// @formatter:off - Persist
		commandExecutorService.transactionalExecute(
				paymentCommander.doPersistTransaction(parentTransaction), 
				Command.withName ("Set Id Payment & Merchant Fee Transaction").command(() -> {
					payment.setId(parentTransaction.getId());
					if(merchantFeeTransaction != null) {
						merchantFeeTransaction.setParentId(parentTransaction.getId());
					}
					return null;
				}), 
				paymentCommander.doPersistPayment(payment),
				merchantFeeTransaction != null ? paymentCommander.doPersistTransaction(merchantFeeTransaction) : Command.skip("Persist Merchant Fee Transaction")
		);
		// @formatter:on

		// @formatter:off - Execute
		String redirectHtml = null;
		String redirectUrl = null;
		try {
			mpgsConnect.initAuthentication(payment, merchant, authorizeCredential);
	
			String redirectResponseUrl = UriComponentsBuilder.fromHttpUrl(webUrl).path("/templates/mpgs-process.html")
					.queryParam("scheme", authorizeCredential.getAuthenticationScheme().name())
					.queryParam("signature", UriUtils.encode(
							coreChannel.getAuthenticator().generateSignature(
								MpgsSecurityUtil.getSignatureRawData(
										MpgsSecureData.builder()
										.paymentId(payment.getId())
										.authenticationScheme(authorizeCredential.getAuthenticationScheme())
										.channel(coreChannel.getConfig().getChannel())
										.build()
								)
							), StandardCharsets.UTF_8)
					)
					.queryParam("confirmCsc", authorizeCredential.isRequireCsc()).toUriString();
	
			AuthenticatePayerResponseDto authenticatePayerResponse = mpgsConnect.authenticatePayer(payment, redirectResponseUrl, authorizeCredential);
	
			redirectHtml = "mpgs_html_form_" + CommonUtils.getNumericUUID();
			redisTemplate.opsForValue().set(redirectHtml, Base64.getEncoder().encodeToString(authenticatePayerResponse.getAuthentication().getRedirectHtml().getBytes()), 1800, TimeUnit.SECONDS); // 30 min
			redirectUrl = UriComponentsBuilder.fromHttpUrl(webUrl).path("/templates/fragment-payment-mpgs-optimize.html").queryParam("form", redirectHtml).build().toUriString();
	
			cardToken.setBankAccountName(authenticatePayerResponse.getSourceOfFunds().getProvided().getCard().getNameOnCard());
			cardToken.setCardNumber(authenticatePayerResponse.getSourceOfFunds().getProvided().getCard().getNumber());
			cardToken.setCardDate(authenticatePayerResponse.getSourceOfFunds().getProvided().getCard().getExpiry().getMonth() + authenticatePayerResponse.getSourceOfFunds().getProvided().getCard().getExpiry().getYear());
			cardToken.setCardBrand(authenticatePayerResponse.getSourceOfFunds().getProvided().getCard().getBrand());
			cardToken.setCardFundingMethod(authenticatePayerResponse.getSourceOfFunds().getProvided().getCard().getFundingMethod());
			cardToken.setCardScheme(authenticatePayerResponse.getSourceOfFunds().getProvided().getCard().getScheme());
			
			payment.setBankAccountName(cardToken.getBankAccountName());
			payment.setCardNumber(cardToken.getCardNumber());
			payment.setCardBrand(cardToken.getCardBrand());
			payment.setCardScheme(cardToken.getCardScheme());
			payment.setCardFundingMethod(cardToken.getCardFundingMethod());
			
			commandExecutorService.transactionalExecute(
					paymentCommander.doPersistPayment(payment)
			);
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
			commandExecutorService.asyncExecute(
					promotionVOs.isEmpty() ? Command.skip("Unlock voucher.") : doUnlockVoucher(corePromotion)
			);
			throw e;
		}
		// @formatter:on

		AuthorizeVO authorizeVO = new AuthorizeVO();
		authorizeVO.setId(payment.getId());
		authorizeVO.setBankCode(payment.getBankCode());
		authorizeVO.setAmount(parentTransaction.getAmount());
		authorizeVO.setMethod(payment.getMethod());
		authorizeVO.setStatus(payment.getStatus());
		authorizeVO.setRedirectHtml(redirectHtml);
		authorizeVO.setRedirectUrl(redirectUrl);
		return authorizeVO;
	}

	// ------------------ FUNCTION ------------------

	protected Transaction createMerchantFeeTransaction(Order order, Transaction parentTransaction, long feeAmount) {
		User channelUser = userService.findByUserName(order.getChannel().toUpperCase())
				.orElseThrow(() -> new RestException(CommonCode.REQUEST_INVALID));
		if (feeAmount <= 0) {
			return null;
		}
		Date date = new Date();
		Transaction transaction = new Transaction();
		transaction.setFromUserId(channelUser.getId());
		transaction.setStatus(TransactionStatus.CREATED);
		transaction.setToUserId(99l);
		transaction.setChannel(order.getChannel());
		transaction.setAmount(feeAmount);
		transaction.setFee(0l);
		transaction.setDiscount(0l);
		transaction.setType(TransactionType.FEE.name());
		transaction.setMethod(Method.INTERNATIONAL_CARD.name());
		transaction.setFeeType(FeeType.FREE.name());
		transaction.setBankCode(parentTransaction.getBankCode());
		transaction.setTransferType(parentTransaction.getTransferType());
		transaction.setRefId(order.getId());
		transaction.setCreateDate(date);
		transaction.setUpdateDate(date);
		transaction.setVerifyCount(0);
		return transaction;
	}

	// ------------------ COMMAND ------------------

	protected NamedCommand<CardToken> doPersistCardToken(CardToken cardToken) {
		return Command.withName("Persist CardToken").command(() -> {
			return cardTokenService.save(cardToken);
		});
	}

	protected NamedCommand<?> doUnlockVoucher(CorePromotion corePromotion) {
		return Command.withName("Unlock Vouchers : Size[" + corePromotion.getPromotions().size() + "]").command(() -> {
			try {
				corePromotion.doUnlock();
			} catch (Exception e) {
				logger.error(e.getMessage(), e);
				throw new RestException(CommonCode.SYSTEM_ERROR, "Có lỗi xảy ra khi unlock promotion.");
			}
			return null;
		});
	}

}
