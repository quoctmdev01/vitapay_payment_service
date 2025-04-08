package vn.paytech.payment.service.facade.payment.napas.authorize;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Date;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

import javax.annotation.PostConstruct;

import org.apache.commons.lang3.ArrayUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.web.util.UriUtils;

import com.fasterxml.jackson.core.JsonProcessingException;

import lombok.RequiredArgsConstructor;
import vn.paytech.payment.channel.CoreChannel;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JCode.OrderCode;
import vn.paytech.payment.common.JCode.PaymentResultCode;
import vn.paytech.payment.common.JConstants.BankIssue;
import vn.paytech.payment.common.JConstants.CardTokenStatus;
import vn.paytech.payment.common.JConstants.Method;
import vn.paytech.payment.common.JConstants.OrderStatus;
import vn.paytech.payment.common.JConstants.OutboxEventStatus;
import vn.paytech.payment.common.JConstants.TokenType;
import vn.paytech.payment.entity.CardToken;
import vn.paytech.payment.entity.Merchant;
import vn.paytech.payment.entity.NapasPayment;
import vn.paytech.payment.entity.NapasPaymentOutboxEvent;
import vn.paytech.payment.entity.NapasRouting;
import vn.paytech.payment.entity.Order;
import vn.paytech.payment.entity.Payment;
import vn.paytech.payment.entity.Provider;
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
import vn.paytech.payment.outbox.napas.NapasPaymentOutboxData;
import vn.paytech.payment.service.InMemoryNapasRoutingService;
import vn.paytech.payment.service.NapasPaymentOutboxEventService;
import vn.paytech.payment.service.NapasPaymentService;
import vn.paytech.payment.service.command.Commands;
import vn.paytech.payment.service.command.NamedCommand;
import vn.paytech.payment.service.facade.fee.io.CalculateFeeData;
import vn.paytech.payment.service.facade.payment.DefaultPaymentProcessor;
import vn.paytech.payment.service.facade.payment.PaymentAuthorizer;
import vn.paytech.payment.service.facade.payment.napas.connect.NapasConnect;
import vn.paytech.payment.service.facade.payment.napas.execute.NapasPaymentExecutor;
import vn.paytech.payment.service.facade.payment.napas.execute.io.NapasExecuteData;
import vn.paytech.payment.utils.AssertUtil;
import vn.paytech.payment.utils.CommonUtils;
import vn.paytech.payment.utils.Utils;

@RequiredArgsConstructor
@Component
public class NapasPaymentAuthorizer extends DefaultPaymentProcessor implements PaymentAuthorizer {

	private static final Logger logger = LoggerFactory.getLogger(NapasPaymentAuthorizer.class);

	protected final NapasConnect napasConnect;
	protected final NapasPaymentExecutor napasPaymentExecutor;
	protected final NapasPaymentService napasPaymentService;
	protected final NapasPaymentOutboxEventService napasPaymentOutboxEventService;
	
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
	
	protected User providerAccount;
	
	@PostConstruct
	private void init() {
		providerAccount = userService.findByUserName(BankIssue.NAPAS.name().toLowerCase()).orElseThrow(() -> new RestException(CommonCode.SYSTEM_ERROR));
	}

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
		String encryptedCardNumberPrefix = null;
		NapasAuthenticationScheme authenticationScheme = null;
		NapasAuthorizeCredential authorizeCredential = null;
		// @formatter:on

		// @formatter:off - Init
		validator.validate(request, NapasAuthorizeRequestCardValidation.class).stream().findFirst().map(c -> c.getMessage()).ifPresent(message -> { throw new RestException(CommonCode.REQUEST_INVALID, message);});
		
		Date date = new Date();
		merchant = coreChannel.getConfig();
		
		request.setAtmCardNo(request.getAtmCardNo().replaceAll(" ", ""));
		encryptedCardNumber = encryptCardNumber(request.getAtmCardNo());
		encryptedCardNumberPrefix = encryptCardNumberPrefix(request.getAtmCardNo());
		cardToken.setCustomerId(order.getPayerId());
		cardToken.setAuthorizationId(napasRouting.getName());
		cardToken.setChannel(order.getChannel());
		cardToken.setBankCode(bankCode);
		cardToken.setPrefix(encryptedCardNumberPrefix);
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
		commandExecutorService.transactional().execute(
				Commands.withName("Persist CardToken").command(() -> {
					return cardTokenService.save(cardToken);
				})
		);
		
		PaymentAuthorizeResponse authorizeVO = authorize(order, Method.CARD, cardToken, coreChannel, authorizeCredential);
		cardToken.setPaymentId(authorizeVO.getId());
		
		commandExecutorService.transactional().execute(
				Commands.withName("Persist CardToken").command(() -> {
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
		
		commandExecutorService.transactional().execute(
				Commands.withName("Persist CardToken").command(() -> {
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
		
		// bổ sung phần chặn đầu thẻ với merchant 97041546,97041547
		String prefix = !Utils.isEmpty(cardToken.getPrefix()) ? cardToken.getPrefix().substring(0, 8) : null;
		String[] newArray = new String[] {"97041546","97041547"}; 
		logger.info("Prefix token : ", prefix);
		if(prefix != null && ArrayUtils.contains(newArray, prefix) && cardToken.getChannel().equals("MYPOINT") && order.getAmount() >= 2000000) {
			logger.info("block card token");
			throw new RestException(CommonCode.REQUEST_INVALID, "Hệ thống bận. Vui lòng thử lại sau!");
		} else if (prefix != null && ArrayUtils.contains(newArray, prefix) && order.getAmount() >= 5000000) {
			logger.info("block card token");
			throw new RestException(CommonCode.REQUEST_INVALID, "Hệ thống bận. Vui lòng thử lại sau!");
		}
	
		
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
		User channelUser = null; 
		// @formatter:on

		// @formatter:off - Validate
		AssertUtil.isTrue(
				OrderStatus.valueOf(order.getStatus()) == OrderStatus.CREATED,
				OrderCode.ORDER_STATUS_INVALID
		);
		// @formatter:on

		// @formatter:off - Init
		channelUser = userService.findByUserName(order.getChannel().toUpperCase()).orElseThrow(() -> new RestException(CommonCode.REQUEST_INVALID));
		authorizeCredential.setDeviceId(order.getCustomerId());
		authorizeCredential.setEnviroment("WebApp");
		long discountAmount = coreChannel.getCorePromotion().calculatePromotionAmount();
		CalculateFeeData calculatePaymentFee = paymentFeeFacade.calculateFee(order.getAmount(), discountAmount, method, order.getChannel());
			// Transaction
		Date date = new Date();
		Transaction parentTransaction = createParentTransaction(order, calculatePaymentFee, providerAccount, date);
		parentTransaction.setBankCode(cardToken.getBankCode());
			// Payment
		Payment payment = createPayment(order, parentTransaction, calculatePaymentFee, date);
		payment.setAuthorizationId(cardToken.getId());
		payment.setBankAccountNumber(authorizeCredential.getAccountNumber());
		payment.setBankAccountName(authorizeCredential.getAccountName());
			// Merchant Fee Transaction
		Transaction merchantFeeTransaction = createMerchantFeeTransaction(order, parentTransaction, calculatePaymentFee, channelUser, date);
			// Napas Payment
		NapasPayment napasPayment = createNapasPayment(order, payment, authorizeCredential, date);
			// OutboxEvent
		NapasPaymentOutboxEvent outboxEvent = new NapasPaymentOutboxEvent();
		outboxEvent.setId(CommonUtils.getNumericUUID());
		outboxEvent.setTraceId(tracer.currentSpan().context().traceIdString());
		outboxEvent.setStatus(OutboxEventStatus.PENDING);
		outboxEvent.setCreatedTime(date);
		outboxEvent.setUpdatedTime(date);
		// @formatter:on
		
		coreChannel.setTransaction(parentTransaction);
		coreChannel.setPayment(payment);

		// @formatter:off - Persist : Parent Transaction và Payment
		commandExecutorService.transactional().execute(
				paymentCommander.doPersistTransaction(parentTransaction),
				Commands.withName("Set Id Payment & Merchant Fee Transaction").command(() -> {
					payment.setId(parentTransaction.getId());
					napasPayment.setId(parentTransaction.getId());
					Optional.ofNullable(merchantFeeTransaction).ifPresent(t -> t.setParentId(parentTransaction.getId()));
					try {
						outboxEvent.setData(mapper.writeValueAsString(new NapasPaymentOutboxData(payment.getId())));
					} catch (JsonProcessingException e) {
						logger.error(e.getMessage(), e);
						throw new RestException(CommonCode.SYSTEM_ERROR);
					}
					return null;
				}), 
				Commands.withName("Persist NapasPaymentOutboxEvent[" + outboxEvent.getId() + "]").command(() -> {
					return napasPaymentOutboxEventService.save(outboxEvent);
				}),
				paymentCommander.doPersistPayment(payment),
				doPersistNapasPayment(napasPayment),
				Optional.ofNullable(merchantFeeTransaction).map(paymentCommander::doPersistTransaction).orElse(Commands.skip("Persist Merchant Fee Transaction"))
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
								.queryParam("correlationId", outboxEvent.getId())
								.queryParam("channel", coreChannel.getConfig().getChannel())
								.queryParam("authenticationScheme", authorizeCredential.getAuthenticationScheme().name())
								.queryParam("signature", UriUtils.encode(coreChannel.getAuthenticator().generateSignature(getSignatureRawData(payment.getId(), coreChannel.getConfig().getChannel(), outboxEvent.getId(), authorizeCredential.getAuthenticationScheme())), StandardCharsets.UTF_8))
								.build().toUriString());
				redisTemplate.opsForValue().set(redirectHtml, Base64.getEncoder().encodeToString(napasForm.getBytes()), 1800, TimeUnit.SECONDS);
				
				redirectUrl = UriComponentsBuilder.fromHttpUrl(htmlFormRedirectUrl).queryParam("form", redirectHtml).build().toUriString();
			} catch (Exception e) {
				logger.error(e.getMessage(), e);
				commandExecutorService.asynchronous().execute(
						doUnlockVoucher(coreChannel)
				);
				throw e;
			} finally {
				commandExecutorService.transactional().asynchronous().execute(
						doPersistNapasPayment(napasPayment)
				);
			}
		} else if (coreChannel.isEnableFreeMinAmountNapas()) {
			logger.info("[NAPAS FREE PAYMENT] Payment <= MinAmount[{}] & Enable Free MinAmount.", minAmount);
			try {
				commandExecutorService.transactional().asynchronous().execute(doDeleteNapasPaymentOutboxEvent(outboxEvent));
				napasPaymentExecutor.selfExecutePayment(
						NapasExecuteData.builder()
						.order(order)
						.parentTransaction(parentTransaction)
						.payment(payment)
						.napasPayment(napasPayment)
						.coreChannel(coreChannel)
						.build()
				);
				redirectUrl = socketServiceClient.generateRedirectUrl(coreChannel, PaymentResultCode.OK, "Giao dịch thành công.");
			} catch (FailureResultRestException e) {
				logger.warn(e.getMessage(), e);
				redirectUrl = socketServiceClient.generateRedirectUrl(coreChannel, PaymentResultCode.FAILED, "Giao dịch thất bại.");
				commandExecutorService.asynchronous().execute(
						doUnlockVoucher(coreChannel)
				);
			} catch (RestException e) {
				logger.warn(e.getMessage(), e);
				redirectUrl = coreChannel.getConfig().isEnablePostPaymentRedirect() ? order.getBackUrl() : socketServiceClient.generateRedirectUrl(coreChannel, PaymentResultCode.PENDING, "Giao dịch đang được xử lý.");
			}
		} else {
			throw new RestException(CommonCode.REQUEST_INVALID, "Tổng tiền thanh toán dưới 2000đ vui lòng chọn phương thức thanh toán khác.");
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
	
 	protected NapasPayment createNapasPayment(Order order, Payment payment, NapasAuthorizeCredential authorizeCredential, Date date) {
		// @formatter:off
		NapasPayment napasPayment = new NapasPayment();
		Optional.ofNullable(order.getProvider()).map(Provider::getName).filter(StringUtils::hasText).ifPresent(napasPayment::setMerchantName);
		napasPayment.setAmount(payment.getAmount());
		napasPayment.setCustomerId(order.getCustomerId());
		napasPayment.setPayerId(order.getPayerId());
		napasPayment.setPayerName(order.getPayerName());
		napasPayment.setPayerAddress(order.getPayerAddress());
		napasPayment.setBankCode(payment.getBankCode());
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
		napasPayment.setDescription(String.format("Thanh toan hoa don %s %s", Utils.vnd(payment.getAmount()), Optional.ofNullable(order.getProvider()).map(Provider::getName).orElse("PAYTECH")));
		napasPayment.setCreateDate(date);
		napasPayment.setUpdateDate(date);
		
		return napasPayment;
		// @formatter:on
	}

	// -------------------- UTILS --------------------

	protected String getSignatureRawData(String paymentId, String channel, String correlationId, NapasAuthenticationScheme authenticationScheme) throws Exception {
		return paymentId + channel + correlationId + authenticationScheme.name();
	}

	protected String encryptCardNumber(String cardNumber) throws IOException {
		return cardNumber.length() > 10 ? String.format("%s%s%s", cardNumber.substring(0, 6),
				getMaskedString(cardNumber.length() - 10), cardNumber.substring(cardNumber.length() - 4))
				: getMaskedString(cardNumber.length());
	}
	
	protected String encryptCardNumberPrefix(String cardNumber) throws IOException {
		return cardNumber.length() > 10 ? String.format("%s%s%s", cardNumber.substring(0, 8),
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
		return Commands.withName("Persist NapasPayment").command(() -> {
			napasPaymentService.save(payment);
			return null;
		});
	}

	protected NamedCommand<Void> doDeleteNapasPaymentOutboxEvent(NapasPaymentOutboxEvent outboxEvent) {
		// @formatter:off
		return Commands.withName("Delete NapasPaymentOutboxEvent.").command(() -> {
			if (napasPaymentOutboxEventService.deleteNapasPaymentOutboxEvent(outboxEvent.getId()) != 1) {
				logger.error("Delete NapasPaymentOutboxEvent[{}] failed.", outboxEvent.getId());
				throw new RestException(CommonCode.SYSTEM_ERROR, "Delete NapasPaymentOutboxEvent thất bại.");
			}
			return null;
		});
		// @formatter:on
	}

	/**
	 * Update NapasPaymentOutboxEvent status
	 */
	public NamedCommand<Void> doUpdateNapasPaymentOutboxEvent(NapasPaymentOutboxEvent outboxEvent,
			OutboxEventStatus status) {
		// @formatter:off
		return Commands.withName("Update NapasPaymentOutboxEvent[" + outboxEvent.getId() + "] status -> " + status).command(() -> {
			outboxEvent.setUpdatedTime(new Date());
			if (napasPaymentOutboxEventService.updateNapasPaymentOutboxEventStatus(outboxEvent.getId(), status, outboxEvent.getStatus(), outboxEvent.getUpdatedTime()) != 1) {
				logger.error("Update NapasPaymentOutboxEvent[{}] status failed. Current Status : {}, Incoming Status : {}", outboxEvent.getId(), outboxEvent.getStatus(), status.name());
				throw new RestException(CommonCode.SYSTEM_ERROR, "Cập nhật trạng thái NapasPaymentOutboxEvent thất bại.");
			}
			outboxEvent.setStatus(status);
			return null;
		});
		// @formatter:on
	}
	
}
