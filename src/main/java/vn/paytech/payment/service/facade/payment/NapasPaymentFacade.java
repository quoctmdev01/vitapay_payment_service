package vn.paytech.payment.service.facade.payment;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import javax.annotation.PostConstruct;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationContext;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.web.util.UriUtils;

import com.fasterxml.jackson.databind.ObjectMapper;

import brave.Tracer;
import lombok.RequiredArgsConstructor;
import vn.paytech.payment.channel.CoreChannel;
import vn.paytech.payment.channel.CoreChannelFactory;
import vn.paytech.payment.client.PaymentServiceClient;
import vn.paytech.payment.client.SocketServiceClient;
import vn.paytech.payment.common.ChannelConstants.AuthenticatedChannel;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JCode.OrderCode;
import vn.paytech.payment.common.JCode.PaymentCode;
import vn.paytech.payment.common.JCode.PaymentResultCode;
import vn.paytech.payment.common.JCode.ProviderCode;
import vn.paytech.payment.common.JConstants;
import vn.paytech.payment.common.JConstants.BankIssue;
import vn.paytech.payment.common.JConstants.CardTokenStatus;
import vn.paytech.payment.common.JConstants.FeeType;
import vn.paytech.payment.common.JConstants.Method;
import vn.paytech.payment.common.JConstants.OrderStatus;
import vn.paytech.payment.common.JConstants.OutboxEventStatus;
import vn.paytech.payment.common.JConstants.PaymentStatus;
import vn.paytech.payment.common.JConstants.PromotionStatus;
import vn.paytech.payment.common.JConstants.Status;
import vn.paytech.payment.common.JConstants.TokenType;
import vn.paytech.payment.common.JConstants.TransactionStatus;
import vn.paytech.payment.common.JConstants.TransactionType;
import vn.paytech.payment.common.JConstants.TransferType;
import vn.paytech.payment.entity.CardToken;
import vn.paytech.payment.entity.Invoice;
import vn.paytech.payment.entity.Merchant;
import vn.paytech.payment.entity.NapasPayment;
import vn.paytech.payment.entity.NapasPaymentOutboxEvent;
import vn.paytech.payment.entity.NapasRouting;
import vn.paytech.payment.entity.Order;
import vn.paytech.payment.entity.Payment;
import vn.paytech.payment.entity.Promotion;
import vn.paytech.payment.entity.Transaction;
import vn.paytech.payment.entity.User;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.exception.result.FailureResultRestException;
import vn.paytech.payment.exception.result.PendingResultRestException;
import vn.paytech.payment.io.AuthorizeVO;
import vn.paytech.payment.io.TransactionBean;
import vn.paytech.payment.io.napas.NapasAuthenticationScheme;
import vn.paytech.payment.io.napas.NapasAuthorizeCredential;
import vn.paytech.payment.io.napas.NapasAuthorizeRequest;
import vn.paytech.payment.io.napas.NapasIpnData;
import vn.paytech.payment.io.napas.NapasIpnRequest;
import vn.paytech.payment.io.napas.NapasRetrieveResponse;
import vn.paytech.payment.io.promotion.PromotionVO;
import vn.paytech.payment.io.token.SavedTokenVO;
import vn.paytech.payment.io.vitapay.OrderVO;
import vn.paytech.payment.outbox.napas.NapasPaymentOutboxData;
import vn.paytech.payment.security.ChannelAuthenticatorService;
import vn.paytech.payment.security.OrderRequestAuthenticatorService;
import vn.paytech.payment.service.CardTokenService;
import vn.paytech.payment.service.CommandExecutorService;
import vn.paytech.payment.service.MerchantService;
import vn.paytech.payment.service.NapasPaymentOutboxEventService;
import vn.paytech.payment.service.NapasPaymentService;
import vn.paytech.payment.service.NapasRoutingService;
import vn.paytech.payment.service.OrderService;
import vn.paytech.payment.service.PaymentService;
import vn.paytech.payment.service.PromotionService;
import vn.paytech.payment.service.TransactionService;
import vn.paytech.payment.service.UserService;
import vn.paytech.payment.service.command.Command;
import vn.paytech.payment.service.command.InvoiceCommander;
import vn.paytech.payment.service.command.NamedCommand;
import vn.paytech.payment.service.command.OrderCommander;
import vn.paytech.payment.service.command.PaymentCommander;
import vn.paytech.payment.service.connect.NapasConnect;
import vn.paytech.payment.service.facade.fee.PaymentFeeFacade;
import vn.paytech.payment.service.facade.fee.io.CalculatePaymentFee;
import vn.paytech.payment.service.promotion.CorePromotion;
import vn.paytech.payment.utils.AssertUtil;
import vn.paytech.payment.utils.CommonUtils;
import vn.paytech.payment.utils.Utils;

@Service
@RequiredArgsConstructor
public class NapasPaymentFacade {

	private static final Logger logger = LoggerFactory.getLogger(NapasPaymentFacade.class);

	protected final NapasConnect napasConnect;
	protected final OrderService orderService;
	protected final PaymentService paymentService;
	protected final NapasPaymentService napasPaymentService;
	protected final TransactionService transactionService;
	protected final UserService userService;
	protected final CardTokenService cardTokenService;
	protected final MerchantService merchantService;
	protected final PromotionService promotionService;
	protected final NapasRoutingService napasRoutingService;
	protected final NapasPaymentOutboxEventService napasPaymentOutboxEventService;
	protected final OrderRequestAuthenticatorService orderRequestAuthenticatorService;
	protected final PaymentFeeFacade paymentFeeFacade;
	protected final PaymentServiceClient paymentServiceClient;
	protected final SocketServiceClient socketServiceClient;
	protected final CoreChannelFactory coreChannelFactory;
	protected final ApplicationContext applicationContext;
	protected final ChannelAuthenticatorService authenticatorService;
	protected final CommandExecutorService commandExecutorService;
	protected final OrderCommander orderCommander;
	protected final PaymentCommander paymentCommander;
	protected final InvoiceCommander invoiceCommander;
	protected final RedisTemplate<String, String> redisTemplate;
	protected final ObjectMapper mapper;
	protected final Tracer tracer;

	@Value("${napas.min.amount:2000}")
	protected long minAmount;

	@Value("${napas.min.enableFree:false}")
	protected boolean enableFreeMinAmount;

	@Value("${napas.ipn}")
	protected String ipnEndpoint;

	@Value("${napas.authorize.htmlForm.redirectUrl}")
	protected String htmlFormRedirectUrl;

	@Value("${socket-service.redirectUrl}")
	private String redirectUrl;

	@Value("${napas.selfVerify:true}")
	protected boolean enableSelfVerify;

	@Value("${payment.module.approvePromotions:false}")
	protected boolean approvePromotions;

	protected DateFormat formatter;

	@PostConstruct
	protected void init() {
		formatter = new SimpleDateFormat("YYYY/MM/DD HH:mm:ss");
	}

	// ------------------ AUTHORIZE ------------------

	public AuthorizeVO authorize(NapasAuthorizeRequest request, String orderKey) throws Exception {
		Order order = orderService.findById(request.getOrderId());
		orderRequestAuthenticatorService.validateRequest(order, orderKey);
		AuthenticatedChannel authenticatedChannel = AuthenticatedChannel.getByName(order.getChannel());
		return StringUtils.hasText(request.getToken()) ? tokenAuthorize(order, authenticatedChannel, request)
				: cardAuthorize(order, authenticatedChannel, request);
	}

	protected AuthorizeVO cardAuthorize(Order order, AuthenticatedChannel authenticatedChannel,
			NapasAuthorizeRequest request) throws Exception {
		String bankCode = request.getBankCode().toLowerCase();
		if (bankCode.contains("_")) {
			String[] lst = bankCode.split("\\_");
			if (lst.length == 2) {
				bankCode = lst[1];
			}
		}

		request.setAtmCardNo(request.getAtmCardNo().replaceAll(" ", ""));
		String encryptedCardNumber = encryptCardNumber(request.getAtmCardNo());

		Date date = new Date();
		CardToken cardToken = new CardToken();
		cardToken.setCustomerId(order.getPayerId());
		cardToken.setChannel(order.getChannel());
		cardToken.setBankCode(bankCode);
		cardToken.setBankIssue(BankIssue.NAPAS.name());
		cardToken.setTokenType(TokenType.DOMESTIC_CARD_TOKEN);
		cardToken.setStatus(CardTokenStatus.CREATED);
		cardToken.setCardDate(
				StringUtils.hasText(request.getAtmExpireMonth()) && StringUtils.hasText(request.getAtmExpireYear())
						? request.getAtmExpireMonth() + request.getAtmExpireYear().substring(2)
						: null);
		cardToken.setCreateDate(date);
		cardToken.setUpdateDate(date);

		Merchant merchant = merchantService.findMerchant(null, authenticatedChannel.name(), Status.ACTIVE)
				.orElseThrow(() -> new RestException(CommonCode.SYSTEM_ERROR));

		// @formatter:off
		commandExecutorService.transactionalExecute(
				Command.withName("Persist CardToken").command(() -> {
					return cardTokenService.save(cardToken);
				})
		);
		
		NapasAuthenticationScheme authenticationScheme = StringUtils.hasText(order.getPayerId()) && merchant.isDomesticCardToken() && order.isSaveToken() ? NapasAuthenticationScheme.PURCHASE_WITH_RETURNED_TOKEN : NapasAuthenticationScheme.PURCHASE_OTP;
		NapasAuthorizeCredential authorizeCredential = new NapasAuthorizeCredential();
		BeanUtils.copyProperties(request, authorizeCredential);
		authorizeCredential.setAuthenticationScheme(authenticationScheme);
		authorizeCredential.setCardDate(cardToken.getCardDate());
		authorizeCredential.setEncryptedCardNumber(encryptedCardNumber);
		
		AuthorizeVO authorizeVO = authorize(order, cardToken, authenticatedChannel, authorizeCredential);
		cardToken.setPaymentId(authorizeVO.getId());
		
		commandExecutorService.transactionalExecute(
				Command.withName("Persist CardToken").command(() -> {
					return cardTokenService.save(cardToken);
				})
		);
		// @formatter:on

		return authorizeVO;
	}

	protected AuthorizeVO tokenAuthorize(Order order, AuthenticatedChannel authenticatedChannel,
			NapasAuthorizeRequest request) throws Exception {
		CardToken cardToken = cardTokenService
				.findById(authenticatorService.decrypt(request.getToken(), authenticatedChannel))
				.orElseThrow(() -> new RestException(CommonCode.SYSTEM_ERROR));
		Merchant merchant = merchantService.findMerchant(null, authenticatedChannel.name(), Status.ACTIVE)
				.orElseThrow(() -> new RestException(CommonCode.SYSTEM_ERROR));
		// @formatter:off
		AssertUtil.isTrue(
				cardToken.getCustomerId().equals(order.getPayerId()), 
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
				merchant.isDomesticCardToken(), 
				CommonCode.FEATURE_NOT_AVAILABLE
		);
		AssertUtil.isTrue(
				AuthenticatedChannel.getByName(cardToken.getChannel()) == authenticatedChannel, 
				CommonCode.REQUEST_INVALID
		);
		NapasAuthorizeCredential authorizeCredential = new NapasAuthorizeCredential();
		BeanUtils.copyProperties(request, authorizeCredential);
		authorizeCredential.setDecryptedToken(authenticatorService.decrypt(cardToken.getToken(), authenticatedChannel));
		authorizeCredential.setAuthenticationScheme(NapasAuthenticationScheme.PURCHASE_OTP);
		// @formatter:on
		return authorize(order, cardToken, authenticatedChannel, authorizeCredential);
	}

	protected AuthorizeVO authorize(Order order, CardToken cardToken, AuthenticatedChannel authenticatedChannel,
			NapasAuthorizeCredential authorizeCredential) throws Exception {
		// @formatter:off - Define Variable
		Transaction parentTransaction = new Transaction();
		Payment payment = new Payment();
		NapasPayment napasPayment = new NapasPayment();
		User napasAccount = null;
		NapasRouting napasRouting = null;
		CorePromotion corePromotion = null;
		List<PromotionVO> promotionVOs = null;
		// @formatter:on

		// @formatter:off - Validate
		AssertUtil.isTrue(
				OrderStatus.valueOf(order.getStatus()) == OrderStatus.CREATED,
				OrderCode.ORDER_STATUS_INVALID
		);
		// @formatter:on

		// @formatter:off - Init variable
		authorizeCredential.setDeviceId(order.getCustomerId());
		authorizeCredential.setEnviroment("WebApp");
		napasRouting = napasRoutingService
				.findNapasRouting(order.getChannel().toUpperCase(), order.getProviderCode().toUpperCase())
				.orElseThrow(() -> new RestException(CommonCode.FEATURE_NOT_AVAILABLE));
		napasAccount = userService.findByUserName(JConstants.NAPAS.toLowerCase()).orElseThrow(() -> new RestException(CommonCode.SYSTEM_ERROR));
		corePromotion = applicationContext.getBean(authenticatedChannel.getPromotionClazz());
		OrderVO orderVO = new OrderVO();
		BeanUtils.copyProperties(order, orderVO);
		corePromotion.setBean(new TransactionBean(orderVO));
		promotionVOs = promotionService.findPromotions(order, PromotionStatus.LOCKED).stream().map(Promotion::getVO).collect(Collectors.toList());
		corePromotion.setPromotions(promotionVOs);
		corePromotion.getBean().setPromotions(promotionVOs);
		long discountAmount = promotionVOs.stream().mapToLong(PromotionVO::getAmount).sum();
		Date date = new Date();
		CalculatePaymentFee calculatePaymentFee = paymentFeeFacade.calculatePaymentFee(order.getAmount(), discountAmount, Method.CARD.name(), order.getChannel());

		// Transaction
		parentTransaction.setFromUserId(napasAccount.getId());
		parentTransaction.setStatus(TransactionStatus.CREATED);
		parentTransaction.setToUserId(99l);
		parentTransaction.setAmount(order.getAmount());
		parentTransaction.setFee(0l);
		parentTransaction.setDiscount(discountAmount);
		parentTransaction.setType(TransactionType.PAYMENT.name());
		parentTransaction.setMethod(Method.CARD.name());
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
		napasPayment.setType(napasRouting.getType());
		napasPayment.setBankAccountName(authorizeCredential.getAtmCardHolder());
		napasPayment.setCardNumber(authorizeCredential.getEncryptedCardNumber());
		napasPayment.setCardDate(authorizeCredential.getCardDate());
		napasPayment.setMethod(payment.getMethod());
		napasPayment.setNapasServiceId(napasRouting.getId());
		napasPayment.setDescription(String.format("Thanh toan hoa don %s %s", Utils.vnd(payment.getAmount()), order.getProvider().getName()));
		napasPayment.setCreateDate(date);
		napasPayment.setUpdateDate(date);
		// @formatter:on

		// @formatter:off - Khởi tạo parent transaction và payment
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
		String redirectHtml = "napas_html_form_" + payment.getId();
		String redirectUrl = null;
		if (payment.getAmount().longValue() >= minAmount) {
			try {
				String napasForm = napasConnect.authorize(napasPayment, authorizeCredential);
				napasForm = napasForm.replaceFirst(":ACTION",
						UriComponentsBuilder.fromHttpUrl(ipnEndpoint)
								.queryParam("paymentId", payment.getId())
								.queryParam("channel", authenticatedChannel.name())
								.queryParam("authenticationScheme", authorizeCredential.getAuthenticationScheme().name())
								.queryParam("signature", UriUtils.encode(authenticatorService.generateSignature(getSignatureRawData(payment.getId(), authenticatedChannel, authorizeCredential.getAuthenticationScheme()), authenticatedChannel), StandardCharsets.UTF_8))
								.build().toUriString());
				redisTemplate.opsForValue().set(redirectHtml, Base64.getEncoder().encodeToString(napasForm.getBytes()), 1800, TimeUnit.SECONDS);
				redirectUrl = UriComponentsBuilder.fromHttpUrl(htmlFormRedirectUrl).queryParam("form", redirectHtml).build().toUriString();
			} catch (Exception e) {
				logger.error(e.getMessage(), e);
				commandExecutorService.asyncExecute(
						promotionVOs.isEmpty() ? Command.skip("Unlock voucher.") : doUnlockVoucher(corePromotion)
				);
				throw e;
			} finally {
				commandExecutorService.transactionalAsyncExecute(
						doPersistNapasPayment(napasPayment)
				);
			}
		} else if (enableFreeMinAmount) {
			logger.info("[NAPAS FREE PAYMENT] Payment <= MinAmount[{}] & Enable Free MinAmount.", minAmount);
			CompletableFuture<NapasPaymentOutboxEvent> outboxEventFuture = null;
			CoreChannel channelOrder = coreChannelFactory.createCoreChannel(order.getChannel());
			channelOrder.setOrder(order);
			channelOrder.setTransaction(parentTransaction);
			try {
				payment.setTransTime(new Date());
				redirectUrl = channelOrder.isEnableRedirect() ? order.getReturnUrl() : socketServiceClient.generateRedirectUrl(PaymentResultCode.OK, "Giao dịch thành công.", order, parentTransaction.getId(), payment.getAmount(), payment.getMethod());
				List<Invoice> invoices = executePayment(order, payment, napasPayment, parentTransaction, merchantFeeTransaction != null ? Collections.singletonList(merchantFeeTransaction) : Collections.emptyList());
				outboxEventFuture = commandExecutorService.supplyAsync(doPersistNapasPaymentOutboxEvent(payment, CommonUtils.getNumericUUID()));
				commandExecutorService.transactionalAsyncExecute(
						doIpnOrderChannel(channelOrder),
						doDeleteNapasPaymentOutboxEvent(outboxEventFuture)
				);
				payBill(payment, invoices, corePromotion, channelOrder);
			} catch (FailureResultRestException e) {
				logger.error(e.getMessage(), e);
				redirectUrl = socketServiceClient.generateRedirectUrl(PaymentResultCode.FAILED, "Giao dịch thất bại.", order, parentTransaction.getId(), payment.getAmount(), payment.getMethod());
				commandExecutorService.asyncExecute(
						promotionVOs.isEmpty() ? Command.skip("Unlock voucher.") : doUnlockVoucher(corePromotion)
				);
			} catch (RestException e) {
				logger.error(e.getMessage(), e);
				redirectUrl = channelOrder.isEnableRedirect() ? order.getBackUrl() : socketServiceClient.generateRedirectUrl(PaymentResultCode.PENDING, "Giao dịch đang được xử lý.", order, parentTransaction.getId(), payment.getAmount(), payment.getMethod());
			}
		}
		// @formatter:on

		AuthorizeVO authorizeVO = new AuthorizeVO();
		authorizeVO.setId(payment.getId());
		authorizeVO.setBankCode(payment.getBankCode());
		authorizeVO.setAmount(parentTransaction.getAmount());
		authorizeVO.setFee(parentTransaction.getFee());
		authorizeVO.setFee(parentTransaction.getDiscount());
		authorizeVO.setMethod(payment.getMethod());
		authorizeVO.setStatus(payment.getStatus());
		authorizeVO.setRedirectHtml(redirectHtml);
		authorizeVO.setRedirectUrl(redirectUrl);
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
		transaction.setMethod(Method.CARD.name());
		transaction.setFeeType(FeeType.FREE.name());
		transaction.setBankCode(parentTransaction.getBankCode());
		transaction.setTransferType(parentTransaction.getTransferType());
		transaction.setRefId(order.getId());
		transaction.setCreateDate(date);
		transaction.setUpdateDate(date);
		transaction.setVerifyCount(0);
		return transaction;
	}

	// ------------------- APPROVE -------------------

	public String approve(NapasIpnRequest ipnRequest) throws Exception {
		Order order = null;
		Payment payment = null;
		NapasPayment napasPayment = null;
		Transaction parentTransaction = null;
		CoreChannel channelOrder = null;
		List<Invoice> invoices = null;
		AuthenticatedChannel authenticatedChannel = null;
		NapasAuthenticationScheme napasAuthenticationScheme = null;
		NapasIpnData ipnData = null;
		CompletableFuture<NapasPaymentOutboxEvent> outboxEventFuture = null;
		CorePromotion corePromotion = null;

		try {
			logger.info("[START] => VERIFY PAYMENT");
			payment = paymentService.findById(ipnRequest.getPaymentId());
			parentTransaction = transactionService.findById(payment.getId());
			napasPayment = napasPaymentService.findById(payment.getId())
					.orElseThrow(() -> new RestException(PaymentCode.PAYMENT_NOT_FOUND));

			// @formatter:off - VERIFY
			commandExecutorService.transactionalExecute(
					paymentCommander.doUpdatePaymentStatus(payment, PaymentStatus.PENDING),
					paymentCommander.doUpdateTransactionStatus(parentTransaction, TransactionStatus.PENDING)
			);
			
			outboxEventFuture = commandExecutorService.supplyAsync(doPersistNapasPaymentOutboxEvent(payment, CommonUtils.getNumericUUID()));
			
			order = orderService.findById(payment.getOrderId());
			channelOrder = coreChannelFactory.createCoreChannel(order.getChannel());
			channelOrder.setOrder(order);
			channelOrder.setTransaction(parentTransaction);
			authenticatedChannel = AuthenticatedChannel.getByName(ipnRequest.getChannel());
			napasAuthenticationScheme = NapasAuthenticationScheme.valueOf(ipnRequest.getAuthenticationScheme());
			corePromotion = applicationContext.getBean(authenticatedChannel.getPromotionClazz());
			OrderVO orderVO = new OrderVO();
			BeanUtils.copyProperties(order, orderVO);
			corePromotion.setBean(new TransactionBean(orderVO));
			List<PromotionVO> promotionVOs = promotionService.findPromotions(order, PromotionStatus.LOCKED).stream().map(Promotion::getVO).collect(Collectors.toList());
			corePromotion.setPromotions(promotionVOs);
			corePromotion.getBean().setPromotions(promotionVOs);
			
			AssertUtil.isTrue(
					!enableSelfVerify || authenticatorService.isVerify(getSignatureRawData(ipnRequest.getPaymentId(), authenticatedChannel, napasAuthenticationScheme), ipnRequest.getSignature(), authenticatedChannel),
					CommonCode.SIGN_INVALID,
					"Chữ ký không hợp lệ"
			);
			ipnData = napasConnect.verifyIpnRequest(ipnRequest, napasPayment);
			// @formatter:on
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
			return socketServiceClient.generateRedirectUrl(
					Optional.ofNullable(channelOrder).flatMap(c -> Optional.of(c.isEnableRedirect())).orElse(false)
							? order.getBackUrl()
							: redirectUrl,
					PaymentResultCode.PENDING, "Giao dịch đang được xử lý.", order, parentTransaction.getId(),
					payment.getAmount(), payment.getMethod());
		}

		CompletableFuture<CardToken> encryptTokenFuture = CompletableFuture.completedFuture(null);

		try {
			// @formatter:off - PAYMENT
			List<Transaction> childTransactions = transactionService.findByParentId(parentTransaction.getId());
			retrieveNapasIpnData(ipnData, parentTransaction, payment, napasPayment);
			for (Transaction transaction : childTransactions) {
				transaction.setBankCode(parentTransaction.getBankCode());
			}
			if (napasAuthenticationScheme == NapasAuthenticationScheme.PURCHASE_WITH_RETURNED_TOKEN) {
				encryptTokenFuture = commandExecutorService.supplyAsync(doEncryptToken(cardTokenService.findById(payment.getAuthorizationId()).orElse(null), ipnData, authenticatedChannel));
			}
			invoices = executePayment(order, payment, napasPayment, parentTransaction, childTransactions);
			// @formatter:on
		} catch (FailureResultRestException e) {
			logger.error(e.getMessage(), e);
			// @formatter:off - FAILED
			commandExecutorService.transactionalAsyncExecute(
					paymentCommander.doUpdatePaymentStatus(payment, PaymentStatus.FAILED),
					paymentCommander.doPersistPayment(payment),
					doPersistNapasPayment(napasPayment),
					paymentCommander.doUpdateTransactionStatus(parentTransaction, TransactionStatus.FAILED),
					doDeleteNapasPaymentOutboxEvent(outboxEventFuture)
			);
			// @formatter:on
			return socketServiceClient.generateRedirectUrl(
					channelOrder.isEnableRedirect() ? order.getBackUrl() : redirectUrl, PaymentResultCode.FAILED,
					Optional.ofNullable(ipnData.getMessage()).orElse("Giao dịch thất bại."), order,
					parentTransaction.getId(), payment.getAmount(), payment.getMethod(),
					StringUtils.hasText(ipnData.getMessage()));
		} catch (RestException e) {
			logger.error(e.getMessage(), e);
			return socketServiceClient.generateRedirectUrl(
					channelOrder.isEnableRedirect() ? order.getBackUrl() : redirectUrl, PaymentResultCode.PENDING,
					"Giao dịch đang được xử lý.", order, parentTransaction.getId(), payment.getAmount(),
					payment.getMethod());
		}

		try {
			CardToken cardToken = encryptTokenFuture.get();
			channelOrder.setToken(cardToken != null ? new SavedTokenVO(cardToken) : null);
		} catch (Exception e) {
			logger.info("Retrive napas token failed.");
			logger.error(e.getMessage(), e);
		}

		// @formatter:off
		commandExecutorService.transactionalAsyncExecute(
				doIpnOrderChannel(channelOrder),
				doDeleteNapasPaymentOutboxEvent(outboxEventFuture)
		);
		// @formatter:on

		// PAY BILL
		payBill(payment, invoices, corePromotion, channelOrder);

		return socketServiceClient.generateRedirectUrl(
				channelOrder.isEnableRedirect() ? order.getReturnUrl() : redirectUrl, PaymentResultCode.OK,
				"Giao dịch thành công.", order, parentTransaction.getId(), payment.getAmount(), payment.getMethod());
	}

	/**
	 * Xử lý giao dịch thu tiền & tạo invoices
	 */
	protected List<Invoice> executePayment(Order order, Payment payment, NapasPayment napasPayment,
			Transaction parentTransaction, List<Transaction> childTransactions) throws Exception {
		// @formatter:off
		logger.info("[START] => EXECUTE PAYMENT");
		List<Invoice> invoices = new ArrayList<Invoice>();
		commandExecutorService.transactionalExecute(
				orderCommander.doUpdateOrderStatus(order, OrderStatus.PENDING),
				paymentCommander.doUpdatePaymentStatus(payment, PaymentStatus.APPROVED),
				paymentCommander.doPersistPayment(payment), 
				doPersistNapasPayment(napasPayment),
				paymentCommander.doProcessMoney(parentTransaction),
				paymentCommander.doPersistTransaction(parentTransaction),
				paymentCommander.doProcessMoney(childTransactions),
				paymentCommander.doPersistTransaction(childTransactions),
				invoiceCommander.doCreateInvoiceAndTransaction(invoices, parentTransaction, order)
		);
		// @formatter:on
		return invoices;
	}

	/**
	 * Gạch hóa đơn và callback cho merchant
	 */
	protected void payBill(Payment payment, List<Invoice> invoices, CorePromotion corePromotion,
			CoreChannel channelOrder) {
		logger.info("[START] => PAY BILL");
		// @formatter:off
		commandExecutorService.asyncExecute(
				approvePromotions && !corePromotion.getPromotions().isEmpty() ? doApproveVoucher(corePromotion) : Command.skip("Approve voucher."),
				invoiceCommander.doApproveInvoices(invoices, payment),
				doApproveOrderChannel(channelOrder)
		);
		// @formatter:on
	}

	/**
	 * Kiểm tra và lấy dữ liệu từ NapasIpnData
	 */
	protected void retrieveNapasIpnData(NapasIpnData ipnData, Transaction parentTransaction, Payment payment,
			NapasPayment napasPayment) {
		try {
			String responseCode = ipnData.getPaymentResult().getResponse() != null
					? ipnData.getPaymentResult().getResponse().getGatewayCode()
					: ipnData.getPaymentResult().getError().getCause();
			String responseMessage = ipnData.getPaymentResult().getResponse() != null
					? ipnData.getPaymentResult().getResponse().getMessage()
					: ipnData.getPaymentResult().getError().getExplanation();
			payment.setResponseCode(responseCode);
			payment.setResponseMessage(responseMessage);
			napasPayment.setIpnRespCode(responseCode);
		} catch (Exception e) {
			logger.warn("Không thể lấy thông tin responseCode, responseMessage từ napas.");
			logger.error(e.getMessage(), e);
		}

		try {
			payment.setRefId(ipnData.getPaymentResult().getTransaction().getId());
			napasPayment.setIpnRespTxn(ipnData.getPaymentResult().getTransaction().getId());
		} catch (Exception e) {
			logger.warn("Không thể lấy ref id từ napas.");
			logger.error(e.getMessage(), e);
		}

		try {
			payment.setBankCode(ipnData.getPaymentResult().getSourceOfFunds().getProvided().getCard().getBrand());
			napasPayment.setBankCode(payment.getBankCode());
			parentTransaction.setBankCode(payment.getBankCode());
			payment.setCardNumber(ipnData.getPaymentResult().getSourceOfFunds().getProvided().getCard().getNumber());
			payment.setTransTime(ipnData.getPaymentResult().getTransaction().getAcquirer().getDate() != null
					? formatter.parse(ipnData.getPaymentResult().getTransaction().getAcquirer().getDate())
					: null);
		} catch (Exception e) {
			logger.warn("Không thể lấy thông tin từ napas.");
			logger.error(e.getMessage(), e);
		}

		switch (Optional.ofNullable(ipnData.getPaymentResult().getResult()).orElseGet(() -> "")) {
		case "SUCCESS":
			break;
		case "FAILURE":
		case "ERROR":
			throw new FailureResultRestException(ProviderCode.PROVIDER_FAILED_RESULT, ipnData.getMessage());
		default:
			throw new PendingResultRestException(ProviderCode.PROVIDER_PENDING_RESULT);
		}
		// @formatter:off
		AssertUtil.isTrue(
				ipnData.getPaymentResult().getTransaction().getAmount().compareTo(payment.getAmount()) == 0,
				ProviderCode.PROVIDER_RESPONSE_ERROR, 
				"Lệch số tiền thanh toán."
		);
		// @formatter:on
	}

	// ------------------- INQUIRY -------------------

	public void inquiryNapasPayment(NapasPaymentOutboxData outboxData) throws Exception {
		logger.info("[START] => INQUIRY PAYMENT : {}", outboxData.getId());
		Payment payment = paymentService.findById(outboxData.getId());
		NapasPayment napasPayment = napasPaymentService.findById(payment.getId()).orElseThrow(
				() -> new RestException(PaymentCode.PAYMENT_NOT_FOUND, "Không tìm thấy thông tin giao dịch Napas."));
		Transaction parentTransaction = transactionService.findById(payment.getId());
		Order order = orderService.findById(payment.getOrderId());
		AuthenticatedChannel authenticatedChannel = AuthenticatedChannel.getByName(order.getChannel());
		CoreChannel channelOrder = coreChannelFactory.createCoreChannel(order.getChannel());
		channelOrder.setOrder(order);
		channelOrder.setTransaction(parentTransaction);
		CorePromotion corePromotion = applicationContext.getBean(authenticatedChannel.getPromotionClazz());
		OrderVO orderVO = new OrderVO();
		BeanUtils.copyProperties(order, orderVO);
		corePromotion.setBean(new TransactionBean(orderVO));
		corePromotion.setRetryUnlockNum(3);

		switch (PaymentStatus.valueOf(payment.getStatus())) {
		case PENDING:
			List<Transaction> childTransactions = transactionService.findByParentId(parentTransaction.getId());
			List<PromotionVO> promotionVOs = promotionService.findPromotions(order, PromotionStatus.LOCKED).stream()
					.map(Promotion::getVO).collect(Collectors.toList());
			corePromotion.getBean().setPromotions(promotionVOs);
			corePromotion.setPromotions(promotionVOs);

			// @formatter:off - Retrieve Result
			NapasRetrieveResponse response = napasConnect.retrieve(napasPayment);
			try {
				retrieveNapasRetrieveResponse(response, parentTransaction, payment, napasPayment);
			} catch (FailureResultRestException e) {
				commandExecutorService.transactionalExecute(
						promotionVOs.isEmpty() ? Command.skip("Unlock voucher.") : doUnlockVoucher(corePromotion),
						paymentCommander.doUpdatePaymentStatus(payment, PaymentStatus.FAILED),
						paymentCommander.doPersistPayment(payment),
						paymentCommander.doUpdateTransactionStatus(parentTransaction, TransactionStatus.FAILED)
				);
				logger.error(e.getMessage(), e);
				return;
			}
			for (Transaction transaction : childTransactions) {
				transaction.setBankCode(parentTransaction.getBankCode());
			}
			// @formatter:on

			// EXECUTE PAYMENT
			List<Invoice> invoices = executePayment(order, payment, napasPayment, parentTransaction, childTransactions);
			// PAY BILL
			payBill(payment, invoices, corePromotion, channelOrder);
		case APPROVED:
			commandExecutorService.execute(doIpnOrderChannel(channelOrder));
		default:
			logger.info("Payment[{}] status [{}] -> Done.", payment.getId(), payment.getStatus());
		}
	}

	protected void retrieveNapasRetrieveResponse(NapasRetrieveResponse response, Transaction parentTransaction,
			Payment payment, NapasPayment napasPayment) {
		AssertUtil.isTrue(response != null, ProviderCode.PROVIDER_CONNECT_TIMEOUT);

		try {
			String responseCode = response.getResponse() != null ? response.getResponse().getGatewayCode()
					: response.getError().getCause();
			String responseMessage = response.getResponse() != null ? response.getResponse().getMessage()
					: response.getError().getExplanation();
			payment.setResponseCode(responseCode);
			payment.setResponseMessage(responseMessage);
			napasPayment.setIpnRespCode(responseCode);
		} catch (Exception e) {
			logger.warn("Không thể lấy thông tin responseCode, responseMessage từ napas.");
			logger.error(e.getMessage(), e);
		}

		try {
			payment.setRefId(response.getTransaction().getId());
			napasPayment.setIpnRespTxn(response.getTransaction().getId());
		} catch (Exception e) {
			logger.warn("Không thể lấy thông tin refId từ napas.");
			logger.error(e.getMessage(), e);
		}

		try {
			payment.setBankCode(response.getSourceOfFunds().getProvided().getCard().getBrand());
			napasPayment.setBankCode(payment.getBankCode());
			parentTransaction.setBankCode(payment.getBankCode());
			payment.setCardNumber(response.getSourceOfFunds().getProvided().getCard().getNumber());
			payment.setTransTime(response.getTransaction().getAcquirer().getDate() != null
					? formatter.parse(response.getTransaction().getAcquirer().getDate())
					: null);
		} catch (Exception e) {
			logger.warn("Không thể lấy thông tin từ napas.");
			logger.error(e.getMessage(), e);
		}

		// @formatter:off
		switch (response.getResult()) {
		case "SUCCESS":
			AssertUtil.isTrue(
					response.getTransaction().getAmount().compareTo(payment.getAmount()) == 0,
					ProviderCode.PROVIDER_RESPONSE_ERROR, 
					"Lệch số tiền thanh toán."
			);
			break;
		case "FAILURE":
			throw new FailureResultRestException(ProviderCode.PROVIDER_FAILED_RESULT);
		default:
			throw new PendingResultRestException(ProviderCode.PROVIDER_PENDING_RESULT);
		}
		
		// @formatter:on
	}

	// -------------------- UTILS --------------------

	protected String getSignatureRawData(String paymentId, AuthenticatedChannel authenticatedChannel,
			NapasAuthenticationScheme authenticationScheme) throws Exception {
		return paymentId + authenticatedChannel.name() + authenticationScheme.name();
	}

	protected String encryptCardNumber(String cardNumber) throws IOException {
		return String.format("%s%s%s", cardNumber.substring(0, 6), getMaskedString(cardNumber.length() - 10),
				cardNumber.substring(cardNumber.length() - 4));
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

	protected NamedCommand<?> doApproveVoucher(CorePromotion corePromotion) {
		return Command.withName("Approve Vouchers : Size[" + corePromotion.getPromotions().size() + "]").command(() -> {
			try {
				corePromotion.doApprove();
			} catch (Exception e) {
				logger.error(e.getMessage(), e);
				throw new RestException(CommonCode.SYSTEM_ERROR, "Có lỗi xảy ra khi approve promotion.");
			}
			return null;
		});
	}

	protected NamedCommand<Void> doApproveOrderChannel(CoreChannel channelOrder) {
		// @formatter:off
		return Command.withName("Channel " + channelOrder.getName() + " approve.").command(() -> {
			try {
				channelOrder.doApprove();
			} catch (Exception e) {
				logger.info(e.getMessage(), e);
				throw new RestException(CommonCode.SYSTEM_ERROR, "Channel " + channelOrder.getName() + " approve xảy ra lỗi.");
			}
			return null;
		});
		// @formatter:on
	}

	protected NamedCommand<Void> doIpnOrderChannel(CoreChannel channelOrder) {
		// @formatter:off
		return Command.withName("Channel " + channelOrder.getName() + " ipn.").command(() -> {
			try {
				channelOrder.doIpn();
			} catch (Exception e) {
				throw new RestException(CommonCode.SYSTEM_ERROR, "Channel " + channelOrder.getName() + " ipn xảy ra lỗi.");
			}
			return null;
		});
		// @formatter:on
	}

	protected NamedCommand<CardToken> doEncryptToken(
	// @formatter:off
			CardToken cardToken, 
			NapasIpnData ipnData, 
			AuthenticatedChannel authenticatedChannel) {
		return Command.withName("Encypt and save token napas").command(() -> {
			try {
				switch (ipnData.getTokenResult().getResult()) {
				case "SUCCESS":
					break;
				default:
					logger.warn("TokenResult[{}] => Skip save token.", ipnData.getTokenResult().getResult());
					return null;
				}
				cardToken.setToken(authenticatorService.encrypt(ipnData.getTokenResult().getToken(), authenticatedChannel));
				cardToken.setMerchantToken(authenticatorService.encrypt(cardToken.getId(), authenticatedChannel));
				cardToken.setStatus(CardTokenStatus.LINKED);
				cardToken.setUpdateDate(new Date());
				cardToken.setCardNumber(ipnData.getTokenResult().getCard().getNumber());
				cardToken.setBankAccountName(ipnData.getTokenResult().getCard().getNameOnCard());
				cardToken.setCardScheme(ipnData.getTokenResult().getCard().getScheme());
				cardToken.setCardBrand(ipnData.getTokenResult().getCard().getBrand());
				cardToken.setBankCode(cardToken.getCardBrand());
				cardTokenService.save(cardToken);
				return cardToken;
			} catch (Exception e) {
				logger.error(e.getMessage(), e);
				throw new RestException(CommonCode.SYSTEM_ERROR, "Không thể mã hóa và save token napas.");
			}
		});
		// @formatter:on
	}

	protected NamedCommand<Void> doPersistNapasPayment(NapasPayment payment) {
		return Command.withName("Persist NapasPayment").command(() -> {
			napasPaymentService.save(payment);
			return null;
		});
	}

	/**
	 * Persist NapasPaymentOutboxEvent
	 */
	protected NamedCommand<NapasPaymentOutboxEvent> doPersistNapasPaymentOutboxEvent(Payment payment, String id) {
		// @formatter:off
		return Command.withName("Persist NapasPaymentOutboxEvent[" + id + "]").command(() -> {
			try {
				Date date = new Date();
				NapasPaymentOutboxEvent outboxEvent = new NapasPaymentOutboxEvent();
				outboxEvent.setId(id);
				outboxEvent.setTraceId(tracer.currentSpan().context().traceIdString());
				outboxEvent.setStatus(OutboxEventStatus.PENDING);
				outboxEvent.setCreatedTime(date);
				outboxEvent.setUpdatedTime(date);
				outboxEvent.setData(mapper.writeValueAsString(new NapasPaymentOutboxData(payment.getId())));
				return napasPaymentOutboxEventService.save(outboxEvent);
			} catch (Exception e) {
				throw new RestException(CommonCode.SYSTEM_ERROR, "Create NapasPaymentOutboxEvent thất bại.");
			}
		});
		// @formatter:on
	}

	protected NamedCommand<Void> doDeleteNapasPaymentOutboxEvent(
			CompletableFuture<NapasPaymentOutboxEvent> outboxEventFuture) {
		// @formatter:off
		return Command.withName("Delete NapasPaymentOutboxEvent.").command(() -> {
			NapasPaymentOutboxEvent outboxEvent = null;
			try {
				outboxEvent = outboxEventFuture.get();
			} catch (Exception e) {
				logger.error("Unable to retrieve NapasPaymentOutboxEvent Future, skip command.");
				logger.error(e.getMessage(), e);
				return null;
			}
			if (napasPaymentOutboxEventService.deleteNapasPaymentOutboxEvent(outboxEvent.getId()) != 1) {
				logger.error("Delete NapasPaymentOutboxEvent[{}] failed.", outboxEvent.getId());
				throw new RestException(CommonCode.SYSTEM_ERROR, "Delete NapasPaymentOutboxEvent thất bại.");
			}
			return null;
		});
		// @formatter:on
	}

	/**
	 * Update MpgsPaymentOutboxEvent status
	 */
	public NamedCommand<Void> doUpdateNapasPaymentOutboxEvent(NapasPaymentOutboxEvent outboxEvent,
			OutboxEventStatus status) {
		// @formatter:off
		return Command.withName("Update NapasPaymentOutboxEvent[" + outboxEvent.getId() + "] status -> " + status).command(() -> {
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
