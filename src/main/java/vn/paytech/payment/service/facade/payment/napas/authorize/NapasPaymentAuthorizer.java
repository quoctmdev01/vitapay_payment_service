package vn.paytech.payment.service.facade.payment.napas.authorize;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Date;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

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
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JCode.OrderCode;
import vn.paytech.payment.common.JCode.PaymentResultCode;
import vn.paytech.payment.common.JConstants.BankIssue;
import vn.paytech.payment.common.JConstants.CardTokenStatus;
import vn.paytech.payment.common.JConstants.FeeType;
import vn.paytech.payment.common.JConstants.Method;
import vn.paytech.payment.common.JConstants.OrderStatus;
import vn.paytech.payment.common.JConstants.PaymentStatus;
import vn.paytech.payment.common.JConstants.TokenType;
import vn.paytech.payment.common.JConstants.TransactionStatus;
import vn.paytech.payment.common.JConstants.TransactionType;
import vn.paytech.payment.common.JConstants.TransferType;
import vn.paytech.payment.entity.CardToken;
import vn.paytech.payment.entity.Merchant;
import vn.paytech.payment.entity.NapasPayment;
import vn.paytech.payment.entity.NapasRouting;
import vn.paytech.payment.entity.Order;
import vn.paytech.payment.entity.Payment;
import vn.paytech.payment.entity.Transaction;
import vn.paytech.payment.entity.User;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.exception.result.FailureResultRestException;
import vn.paytech.payment.io.napas.NapasAuthenticationScheme;
import vn.paytech.payment.io.napas.NapasAuthorizeCredential;
import vn.paytech.payment.io.napas.NapasAuthorizeRequestValidationDefiner;
import vn.paytech.payment.io.napas.NapasAuthorizeRequestValidationDefiner.NapasAuthorizeRequestAccountValidation;
import vn.paytech.payment.io.napas.NapasAuthorizeRequestValidationDefiner.NapasAuthorizeRequestCardValidation;
import vn.paytech.payment.io.napas.NapasAuthorizeRequestValidationDefiner.NapasAuthorizeRequestTokenValidation;
import vn.paytech.payment.io.payment.PaymentAuthorizeRequest;
import vn.paytech.payment.io.payment.PaymentAuthorizeResponse;
import vn.paytech.payment.service.InMemoryNapasRoutingService;
import vn.paytech.payment.service.NapasPaymentService;
import vn.paytech.payment.service.command.Command;
import vn.paytech.payment.service.command.NamedCommand;
import vn.paytech.payment.service.facade.fee.io.CalculateFeeData;
import vn.paytech.payment.service.facade.payment.DefaultPaymentProcessor;
import vn.paytech.payment.service.facade.payment.PaymentAuthorizer;
import vn.paytech.payment.service.facade.payment.napas.connect.NapasConnect;
import vn.paytech.payment.service.facade.payment.napas.execute.NapasPaymentExecutor;
import vn.paytech.payment.service.facade.payment.napas.execute.io.NapasExecuteData;
import vn.paytech.payment.utils.AssertUtil;
import vn.paytech.payment.utils.Utils;

@RequiredArgsConstructor
@Component
public class NapasPaymentAuthorizer extends DefaultPaymentProcessor implements PaymentAuthorizer {

	private static final Logger logger = LoggerFactory.getLogger(NapasPaymentAuthorizer.class);

	protected final NapasConnect napasConnect;
	protected final NapasPaymentExecutor napasPaymentExecutor;
	protected final NapasPaymentService napasPaymentService;

	protected final InMemoryNapasRoutingService napasRoutingService;
	protected final RedisTemplate<String, String> redisTemplate;

	@Value("${napas.min.amount:2000}")
	protected long minAmount;

	@Value("${napas.min.enableFree:false}")
	protected boolean enableFreeMinAmount;

	@Value("${napas.ipn}")
	protected String ipnEndpoint;

	@Value("${napas.authorize.htmlForm.redirectUrl}")
	protected String htmlFormRedirectUrl;

	@Value("${napas.authorize.htmlForm.prefix:napas_html_form_}")
	protected String htmlFormRedirectUrlPrefix;

	@Value("${socket-service.redirectUrl}")
	protected String redirectUrl;

	// ------------------ AUTHORIZE ------------------

	@Override
	public PaymentAuthorizeResponse authorize(PaymentAuthorizeRequest request) throws Exception {
		Order order = null;
		CoreChannel coreChannel = null;
		NapasRouting napasRouting = null;

		AssertUtil.isTrue(validator.validate(request, NapasAuthorizeRequestValidationDefiner.class).isEmpty());

		order = orderService.findById(request.getOrderId());
		coreChannel = coreChannelFactory.createCoreChannel(order);
		orderRequestAuthenticatorService.validateRequest(order, request.getOrderKey());
		napasRouting = napasRoutingService
				.findNapasRouting(order.getChannel().toUpperCase(), order.getProviderCode().toUpperCase())
				.orElseThrow(() -> new RestException(CommonCode.FEATURE_NOT_AVAILABLE));

		// @formatter:off
		switch (Optional.ofNullable(request.getType()).orElseThrow(() -> new RestException(CommonCode.REQUEST_INVALID, "Phương thức thanh toán không hợp lệ."))) {
		case "CARD":
			return cardAuthorize(order, coreChannel, napasRouting, request);
		case "DOMESTIC_CARD_TOKEN":
			return tokenAuthorize(order, coreChannel, napasRouting, request);
		case "DOMESTIC_BANK_ACCOUNT_NUMBER":
			return accountAuthorize(order, coreChannel, napasRouting, request);
		default:
			throw new RestException(CommonCode.REQUEST_INVALID, "Phương thức thanh toán không hợp lệ.");
		}
		// @formatter:on
	}

	protected PaymentAuthorizeResponse cardAuthorize(Order order, CoreChannel coreChannel, NapasRouting napasRouting,
			PaymentAuthorizeRequest request) throws Exception {
		// @formatter:off - Define
		CardToken cardToken = new CardToken();
		Merchant merchant = null;
		String bankCode = null;
		String encryptedCardNumber = null;
		NapasAuthenticationScheme authenticationScheme = null;
		NapasAuthorizeCredential authorizeCredential = null;
		// @formatter:on

		// @formatter:off - Init
		validator.validate(request, NapasAuthorizeRequestCardValidation.class).stream().findFirst().map(c -> c.getMessage()).ifPresent(message -> { throw new RestException(CommonCode.REQUEST_INVALID, message);});
		
		Date date = new Date();
		merchant = coreChannel.getConfig();
		bankCode = request.getBankCode().toLowerCase();
		if (bankCode.contains("_")) {
			String[] lst = bankCode.split("\\_");
			if (lst.length == 2) {
				bankCode = lst[1];
			}
		}
		
		request.setAtmCardNo(request.getAtmCardNo().replaceAll(" ", ""));
		encryptedCardNumber = encryptCardNumber(request.getAtmCardNo());
		cardToken.setCustomerId(order.getPayerId());
		cardToken.setAuthorizationId(napasRouting.getName());
		cardToken.setChannel(order.getChannel());
		cardToken.setBankCode(bankCode);
		cardToken.setBankIssue(BankIssue.NAPAS.name());
		cardToken.setTokenType(TokenType.DOMESTIC_CARD_TOKEN);
		cardToken.setStatus(CardTokenStatus.CREATED);
		cardToken.setCardDate(StringUtils.hasText(request.getAtmExpireMonth()) && StringUtils.hasText(request.getAtmExpireYear()) ? request.getAtmExpireMonth() + request.getAtmExpireYear().substring(2) : null);
		cardToken.setCreateDate(date);
		cardToken.setUpdateDate(date);
		
		authenticationScheme = StringUtils.hasText(order.getPayerId()) && merchant.isDomesticCardToken() && (order.isSaveToken() || request.isSaveCardInfo()) ? NapasAuthenticationScheme.PURCHASE_WITH_RETURNED_TOKEN : NapasAuthenticationScheme.PURCHASE_OTP;
		authorizeCredential = new NapasAuthorizeCredential();
		BeanUtils.copyProperties(request, authorizeCredential);
		authorizeCredential.setAtmCardHolder(authorizeCredential.getAtmCardHolder().toUpperCase());
		authorizeCredential.setAuthenticationScheme(authenticationScheme);
		authorizeCredential.setCardDate(cardToken.getCardDate());
		authorizeCredential.setEncryptedCardNumber(encryptedCardNumber);
		authorizeCredential.setAuthorizationRouteId(napasRouting.getId());
		authorizeCredential.setAuthorizationId(napasRouting.getName());
		authorizeCredential.setAuthorizationType(napasRouting.getType());
		// @formatter:on

		// @formatter:off - Execute
		commandExecutorService.transactionalExecute(
				Command.withName("Persist CardToken").command(() -> {
					return cardTokenService.save(cardToken);
				})
		);
		
		PaymentAuthorizeResponse authorizeVO = authorize(order, Method.CARD, cardToken, coreChannel, authorizeCredential);
		cardToken.setPaymentId(authorizeVO.getId());
		
		commandExecutorService.transactionalExecute(
				Command.withName("Persist CardToken").command(() -> {
					return cardTokenService.save(cardToken);
				})
		);
		// @formatter:on

		return authorizeVO;
	}

	protected PaymentAuthorizeResponse accountAuthorize(Order order, CoreChannel coreChannel, NapasRouting napasRouting,
			PaymentAuthorizeRequest request) throws Exception {
		// @formatter:off - Define
		CardToken cardToken = new CardToken();
		String bankCode = null;
		NapasAuthenticationScheme authenticationScheme = null;
		NapasAuthorizeCredential authorizeCredential = null;
		// @formatter:on

		// @formatter:off - Init
		validator.validate(request, NapasAuthorizeRequestAccountValidation.class).stream().findFirst().map(c -> c.getMessage()).ifPresent(message -> { throw new RestException(CommonCode.REQUEST_INVALID, message);});
		
		bankCode = request.getBankCode().toLowerCase();
		if (bankCode.contains("_")) {
			String[] lst = bankCode.split("\\_");
			if (lst.length == 2) {
				bankCode = lst[1];
			}
		}
		
		Date date = new Date();
		cardToken.setCustomerId(order.getPayerId());
		cardToken.setAuthorizationId(napasRouting.getName());
		cardToken.setChannel(order.getChannel());
		cardToken.setBankCode(bankCode);
		cardToken.setBankIssue(BankIssue.NAPAS.name());
		cardToken.setBankAccountNumber(request.getAccountNumber());
		cardToken.setBankAccountName(request.getAccountName());
		cardToken.setTokenType(TokenType.DOMESTIC_CARD_TOKEN);
		cardToken.setStatus(CardTokenStatus.CREATED);
		cardToken.setCreateDate(date);
		cardToken.setUpdateDate(date);
		
		commandExecutorService.transactionalExecute(
				Command.withName("Persist CardToken").command(() -> {
					return cardTokenService.save(cardToken);
				})
		);
		
		authenticationScheme = NapasAuthenticationScheme.PURCHASE_ACCOUNT;
		authorizeCredential = new NapasAuthorizeCredential();
		BeanUtils.copyProperties(request, authorizeCredential);
		authorizeCredential.setAuthenticationScheme(authenticationScheme);
		authorizeCredential.setAuthorizationRouteId(napasRouting.getId());
		authorizeCredential.setAuthorizationId(napasRouting.getName());
		authorizeCredential.setAuthorizationType(napasRouting.getType());
		// @formatter:on

		return authorize(order, Method.DOMESTIC_BANK_ACCOUNT_NUMBER, cardToken, coreChannel, authorizeCredential);
	}

	protected PaymentAuthorizeResponse tokenAuthorize(Order order, CoreChannel coreChannel, NapasRouting napasRouting,
			PaymentAuthorizeRequest request) throws Exception {
		// @formatter:off
		CardToken cardToken = null;
		
		validator.validate(request, NapasAuthorizeRequestTokenValidation.class).stream().findFirst().map(c -> c.getMessage()).ifPresent(message -> { throw new RestException(CommonCode.REQUEST_INVALID, message);});

		try {
			cardToken = cardTokenService.findById(coreChannel.getAuthenticator().decrypt(request.getToken())).orElseThrow(() -> new RestException(CommonCode.SYSTEM_ERROR));
		} catch (RestException e) {
			throw e;
		} catch (Exception e) {
			throw new RestException(CommonCode.REQUEST_INVALID, "Token thanh toán không hợp lệ.");
		}
		
		AssertUtil.isTrue(
				cardToken.getCustomerId().equals(order.getPayerId()), 
				CommonCode.REQUEST_INVALID
		);
		AssertUtil.isTrue(
				cardToken.getAuthorizationId().equals(napasRouting.getName()), 
				CommonCode.REQUEST_INVALID
		);
		AssertUtil.isTrue(
				cardToken.getTokenType() == TokenType.DOMESTIC_CARD_TOKEN, 
				CommonCode.REQUEST_INVALID
		);
		AssertUtil.isTrue(
				cardToken.getStatus() == CardTokenStatus.LINKED, 
				CommonCode.REQUEST_INVALID
		);
		AssertUtil.isTrue(
				coreChannel.getConfig().isDomesticCardToken(), 
				CommonCode.FEATURE_NOT_AVAILABLE
		);
		AssertUtil.isTrue(
				cardToken.getChannel().equals(coreChannel.getConfig().getChannel()), 
				CommonCode.REQUEST_INVALID
		);
		
		NapasAuthorizeCredential authorizeCredential = new NapasAuthorizeCredential();
		BeanUtils.copyProperties(request, authorizeCredential);
		authorizeCredential.setDecryptedToken(coreChannel.getAuthenticator().decrypt(cardToken.getToken()));
		authorizeCredential.setAuthenticationScheme(NapasAuthenticationScheme.PURCHASE_OTP);
		authorizeCredential.setAuthorizationId(cardToken.getAuthorizationId());
		authorizeCredential.setAuthorizationRouteId(napasRouting.getId());
		authorizeCredential.setAuthorizationType(napasRouting.getType());
		return authorize(order, Method.CARD, cardToken, coreChannel, authorizeCredential);
		// @formatter:on
	}

	protected PaymentAuthorizeResponse authorize(Order order, Method method, CardToken cardToken,
			CoreChannel coreChannel, NapasAuthorizeCredential authorizeCredential) throws Exception {
		// @formatter:off - Define
		Transaction parentTransaction = new Transaction();
		Payment payment = new Payment();
		NapasPayment napasPayment = new NapasPayment();
		User napasAccount = null;
		// @formatter:on

		// @formatter:off - Validate
		AssertUtil.isTrue(
				OrderStatus.valueOf(order.getStatus()) == OrderStatus.CREATED,
				OrderCode.ORDER_STATUS_INVALID
		);
		// @formatter:on

		// @formatter:off - Init
		napasAccount = userService.findByUserName(BankIssue.NAPAS.name().toLowerCase()).orElseThrow(() -> new RestException(CommonCode.SYSTEM_ERROR));
		authorizeCredential.setDeviceId(order.getCustomerId());
		authorizeCredential.setEnviroment("WebApp");
		coreChannel.setTransaction(parentTransaction);
		coreChannel.setPayment(payment);
		long discountAmount = coreChannel.getCorePromotion().calculatePromotionAmount();
		CalculateFeeData calculatePaymentFee = paymentFeeFacade.calculateFee(order.getAmount(), discountAmount, Method.CARD.name(), order.getChannel());

		// Transaction
		Date date = new Date();
		parentTransaction.setFromUserId(napasAccount.getId());
		parentTransaction.setStatus(TransactionStatus.CREATED);
		parentTransaction.setToUserId(99l);
		parentTransaction.setAmount(order.getAmount());
		parentTransaction.setFee(0l);
		parentTransaction.setDiscount(discountAmount);
		parentTransaction.setType(TransactionType.PAYMENT.name());
		parentTransaction.setMethod(method.name());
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
		payment.setAmount(calculatePaymentFee.getPaymentAmount());
		payment.setStatus(PaymentStatus.CREATED);
		payment.setType(TransactionType.PAYMENT.name());
		payment.setBankCode(parentTransaction.getBankCode());
		payment.setMethod(parentTransaction.getMethod());
		payment.setAuthorizationId(cardToken.getId());
		payment.setPayerId(order.getPayerId());
		payment.setPayerName(order.getPayerName());
		payment.setPayerEmail(order.getPayerEmail());
		payment.setBankAccountNumber(authorizeCredential.getAccountNumber());
		payment.setBankAccountName(authorizeCredential.getAccountName());
		payment.setCreateDate(date);
		payment.setUpdateDate(date);

		// Napas Payment
		napasPayment.setMerchantName(order.getProvider().getName());
		napasPayment.setAmount(payment.getAmount());
		napasPayment.setCustomerId(order.getCustomerId());
		napasPayment.setPayerId(order.getPayerId());
		napasPayment.setPayerName(order.getPayerName());
		napasPayment.setPayerAddress(order.getPayerAddress());
		napasPayment.setBankCode(parentTransaction.getBankCode());
		napasPayment.setIpAddress(authorizeCredential.getIpAddress());
		napasPayment.setDeviceId(authorizeCredential.getDeviceId());
		napasPayment.setApiOperation(authorizeCredential.getAuthenticationScheme().name());
		napasPayment.setChannel(order.getChannel());
		napasPayment.setType(authorizeCredential.getAuthorizationType());
		napasPayment.setBankAccountName(authorizeCredential.getAtmCardHolder());
		napasPayment.setBankAccountNumber(authorizeCredential.getAccountNumber());
		napasPayment.setCardNumber(authorizeCredential.getEncryptedCardNumber());
		napasPayment.setCardDate(authorizeCredential.getCardDate());
		napasPayment.setMethod(payment.getMethod());
		napasPayment.setNapasServiceId(authorizeCredential.getAuthorizationRouteId());
		napasPayment.setDescription(String.format("Thanh toan hoa don %s %s", Utils.vnd(payment.getAmount()), order.getProvider().getName()));
		napasPayment.setCreateDate(date);
		napasPayment.setUpdateDate(date);
		// @formatter:on

		// @formatter:off - Persist : Parent Transaction và Payment
		commandExecutorService.transactionalExecute(
				paymentCommander.doPersistTransaction(parentTransaction),
				Command.withName("Set Id Payment & Merchant Fee Transaction").command(() -> {
					payment.setId(parentTransaction.getId());
					napasPayment.setId(parentTransaction.getId());
					if (merchantFeeTransaction != null) {
						merchantFeeTransaction.setParentId(parentTransaction.getId());
					}
					return null;
				}), 
				paymentCommander.doPersistPayment(payment),
				doPersistNapasPayment(napasPayment),
				merchantFeeTransaction != null ? paymentCommander.doPersistTransaction(merchantFeeTransaction) : Command.skip("Persist Merchant Fee Transaction")
		);
		// @formatter:on

		// @formatter:off - Authorize
		String redirectHtml = htmlFormRedirectUrlPrefix + payment.getId();
		String redirectUrl = null;
		if (payment.getAmount().longValue() >= minAmount) {
			try {
				String napasForm = napasConnect.authorize(napasPayment, authorizeCredential);
				napasForm = napasForm.replaceFirst(":ACTION",
						UriComponentsBuilder.fromHttpUrl(ipnEndpoint)
								.queryParam("paymentId", payment.getId())
								.queryParam("channel", coreChannel.getConfig().getChannel())
								.queryParam("authenticationScheme", authorizeCredential.getAuthenticationScheme().name())
								.queryParam("signature", UriUtils.encode(coreChannel.getAuthenticator().generateSignature(getSignatureRawData(payment.getId(), coreChannel.getConfig().getChannel(), authorizeCredential.getAuthenticationScheme())), StandardCharsets.UTF_8))
								.build().toUriString());
				redisTemplate.opsForValue().set(redirectHtml, Base64.getEncoder().encodeToString(napasForm.getBytes()), 1800, TimeUnit.SECONDS);
				redirectUrl = UriComponentsBuilder.fromHttpUrl(htmlFormRedirectUrl).queryParam("form", redirectHtml).build().toUriString();
			} catch (Exception e) {
				logger.error(e.getMessage(), e);
				commandExecutorService.asyncExecute(
						doUnlockVoucher(coreChannel)
				);
				throw e;
			} finally {
				commandExecutorService.transactionalAsyncExecute(
						doPersistNapasPayment(napasPayment)
				);
			}
		} else if (enableFreeMinAmount) {
			logger.info("[NAPAS FREE PAYMENT] Payment <= MinAmount[{}] & Enable Free MinAmount.", minAmount);
			try {
				napasPaymentExecutor.selfExecutePayment(
						NapasExecuteData.builder()
						.order(order)
						.parentTransaction(parentTransaction)
						.payment(payment)
						.napasPayment(napasPayment)
						.coreChannel(coreChannel)
						.build()
				);
				redirectUrl = socketServiceClient.generateRedirectUrl(
						coreChannel.getConfig().isEnablePostPaymentRedirect() ? order.getReturnUrl() : this.redirectUrl, PaymentResultCode.OK,
						"Giao dịch thành công.", order, parentTransaction.getId(), payment.getAmount(), payment.getMethod());
			} catch (FailureResultRestException e) {
				logger.warn(e.getMessage(), e);
				redirectUrl = socketServiceClient.generateRedirectUrl(PaymentResultCode.FAILED, "Giao dịch thất bại.", order, parentTransaction.getId(), payment.getAmount(), payment.getMethod());
				commandExecutorService.asyncExecute(
						doUnlockVoucher(coreChannel)
				);
			} catch (RestException e) {
				logger.warn(e.getMessage(), e);
				redirectUrl = coreChannel.getConfig().isEnablePostPaymentRedirect() ? order.getBackUrl() : socketServiceClient.generateRedirectUrl(PaymentResultCode.PENDING, "Giao dịch đang được xử lý.", order, parentTransaction.getId(), payment.getAmount(), payment.getMethod());
			}
		} else {
			throw new RestException(CommonCode.REQUEST_INVALID, "Giá trị giao dịch không đủ điều kiện với phương thức thanh toán.");
		}
		// @formatter:on

		PaymentAuthorizeResponse authorizeVO = new PaymentAuthorizeResponse();
		authorizeVO.setId(payment.getId());
		authorizeVO.setBankCode(payment.getBankCode());
		authorizeVO.setAmount(parentTransaction.getAmount());
		authorizeVO.setFee(parentTransaction.getFee());
		authorizeVO.setFee(parentTransaction.getDiscount());
		authorizeVO.setMethod(payment.getMethod());
		authorizeVO.setStatus(payment.getStatus());
		authorizeVO.setRedirectHtml(redirectHtml);
		authorizeVO.setRedirectUrl(redirectUrl);

		logger.info("Response NAPAS : {}", authorizeVO);

		return authorizeVO;
	}

	/**
	 * @param fee : Merchant fee amount
	 */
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
		transaction.setMethod(parentTransaction.getMethod());
		transaction.setFeeType(FeeType.FREE.name());
		transaction.setBankCode(parentTransaction.getBankCode());
		transaction.setTransferType(parentTransaction.getTransferType());
		transaction.setRefId(order.getId());
		transaction.setCreateDate(date);
		transaction.setUpdateDate(date);
		transaction.setVerifyCount(0);
		return transaction;
	}

	// -------------------- UTILS --------------------

	protected String getSignatureRawData(String paymentId, String channel,
			NapasAuthenticationScheme authenticationScheme) throws Exception {
		return paymentId + channel + authenticationScheme.name();
	}

	protected String encryptCardNumber(String cardNumber) throws IOException {
		return cardNumber.length() > 10 ? String.format("%s%s%s", cardNumber.substring(0, 6),
				getMaskedString(cardNumber.length() - 10), cardNumber.substring(cardNumber.length() - 4))
				: getMaskedString(cardNumber.length());
	}

	private String getMaskedString(int length) {
		StringBuilder sb = new StringBuilder(length);
		for (int i = 0; i < length; i++) {
			sb.append('*');
		}
		return sb.toString();
	}

	protected String generateIpnUrl(String url, PaymentResultCode code) {
		try {
			UriComponentsBuilder.fromHttpUrl(url).queryParam("payment-result", code.getCode()).build().toUriString();
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
		}
		return url;
	}

	// ------------------- COMMANDS ------------------

	protected NamedCommand<Void> doPersistNapasPayment(NapasPayment payment) {
		return Command.withName("Persist NapasPayment").command(() -> {
			napasPaymentService.save(payment);
			return null;
		});
	}

}
