package vn.paytech.payment.service.facade.payment.mpgs.execute;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

import javax.annotation.PostConstruct;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import com.fasterxml.jackson.databind.ObjectMapper;

import brave.Tracer;
import lombok.RequiredArgsConstructor;
import vn.paytech.payment.channel.CoreChannel;
import vn.paytech.payment.channel.CoreChannelFactory;
import vn.paytech.payment.client.SocketServiceClient;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JCode.PaymentCode;
import vn.paytech.payment.common.JCode.PaymentResultCode;
import vn.paytech.payment.common.JCode.ProviderCode;
import vn.paytech.payment.common.JConstants;
import vn.paytech.payment.common.JConstants.Method;
import vn.paytech.payment.common.JConstants.OrderStatus;
import vn.paytech.payment.common.JConstants.OutboxEventStatus;
import vn.paytech.payment.common.JConstants.PaymentStatus;
import vn.paytech.payment.common.JConstants.PromotionStatus;
import vn.paytech.payment.common.JConstants.TransactionStatus;
import vn.paytech.payment.entity.CardToken;
import vn.paytech.payment.entity.Invoice;
import vn.paytech.payment.entity.Merchant;
import vn.paytech.payment.entity.MpgsPaymentOutboxEvent;
import vn.paytech.payment.entity.Order;
import vn.paytech.payment.entity.Payment;
import vn.paytech.payment.entity.Promotion;
import vn.paytech.payment.entity.Transaction;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.exception.result.FailureResultRestException;
import vn.paytech.payment.exception.result.PendingResultRestException;
import vn.paytech.payment.io.TransactionBean;
import vn.paytech.payment.io.mpgs.ApprovePaymentResponseDto;
import vn.paytech.payment.io.mpgs.MpgsAuthenticationScheme;
import vn.paytech.payment.io.mpgs.RiskDto;
import vn.paytech.payment.io.mpgs.RiskResponseDto;
import vn.paytech.payment.io.promotion.PromotionVO;
import vn.paytech.payment.io.vitapay.OrderVO;
import vn.paytech.payment.outbox.mpgs.MpgsPaymentOutboxData;
import vn.paytech.payment.service.CardTokenService;
import vn.paytech.payment.service.CommandExecutorService;
import vn.paytech.payment.service.MerchantService;
import vn.paytech.payment.service.MpgsPaymentOutboxEventService;
import vn.paytech.payment.service.OrderService;
import vn.paytech.payment.service.PaymentService;
import vn.paytech.payment.service.PromotionService;
import vn.paytech.payment.service.TransactionService;
import vn.paytech.payment.service.command.Command;
import vn.paytech.payment.service.command.InvoiceCommander;
import vn.paytech.payment.service.command.NamedCommand;
import vn.paytech.payment.service.command.OrderCommander;
import vn.paytech.payment.service.command.PaymentCommander;
import vn.paytech.payment.service.facade.payment.mpgs.connect.MpgsConnect;
import vn.paytech.payment.service.facade.payment.mpgs.connect.io.MpgsApprovePaymentCredential;
import vn.paytech.payment.service.facade.payment.mpgs.exception.PaymentReviewException;
import vn.paytech.payment.service.facade.payment.mpgs.execute.io.MpgsExecuteData;
import vn.paytech.payment.service.facade.payment.mpgs.execute.io.MpgsIpnResult;
import vn.paytech.payment.service.facade.payment.mpgs.util.MpgsSecurityUtil;
import vn.paytech.payment.service.facade.payment.mpgs.util.io.MpgsSecureData;
import vn.paytech.payment.service.promotion.CorePromotion;
import vn.paytech.payment.utils.AssertUtil;
import vn.paytech.payment.utils.CommonUtils;

@Component
@RequiredArgsConstructor
public class MpgsPaymentExecutor {

	private static final Logger logger = LoggerFactory.getLogger(MpgsPaymentExecutor.class);

	protected final OrderService orderService;
	protected final PaymentService paymentService;
	protected final TransactionService transactionService;
	protected final MerchantService merchantService;
	protected final CardTokenService cardTokenService;
	protected final PromotionService promotionService;
	protected final MpgsPaymentOutboxEventService mpgsPaymentOutboxEventService;
	protected final CoreChannelFactory coreChannelFactory;
	protected final ApplicationContext applicationContext;
	protected final SocketServiceClient socketServiceClient;
	protected final OrderCommander orderCommander;
	protected final PaymentCommander paymentCommander;
	protected final InvoiceCommander invoiceCommander;
	protected final CommandExecutorService commandExecutorService;

	protected final MpgsConnect mpgsConnect;
	protected final Tracer tracer;
	protected final ObjectMapper mapper;

	@Value("${socket-service.redirectUrl}")
	protected String redirectUrl;

	@Value("${payment.module.approvePromotions:false}")
	protected boolean approvePromotions;

	@Value("${mpgs.auth.subMerchant.enable:true}")
	protected boolean enableSubmerchant;

	protected DateFormat formatter;

	@PostConstruct
	protected void init() {
		formatter = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSXXX");
	}

	// ------------------- APPROVE -------------------

	public String approve(MpgsIpnResult ipnResult) throws Exception {
		// @formatter:off - Define
		Order order = null;
		Payment payment = null;
		Transaction parentTransaction = null;
		CardToken cardToken = null;
		Merchant merchant = null;
		CoreChannel coreChannel = null;
		CorePromotion corePromotion = null;
		List<PromotionVO> promotionVOs = null;
		CompletableFuture<MpgsPaymentOutboxEvent> outboxEventFuture = null;
		List<Transaction> childTransactions = null;
		List<Invoice> invoices = null;
		// @formatter:on

		// @formatter:off - Init
		try {
			order = orderService.findById(ipnResult.getOrderId());
			payment = paymentService.findById(ipnResult.getTransactionId());
			parentTransaction = transactionService.findById(ipnResult.getTransactionId());
			childTransactions = transactionService.findByParentId(parentTransaction.getId());
			coreChannel = coreChannelFactory.createCoreChannel(order.getChannel());
			coreChannel.setOrder(order);
			coreChannel.setTransaction(parentTransaction);
			coreChannel.setPayment(payment);
			cardToken = cardTokenService
					.findById(Optional.ofNullable(payment.getAuthorizationId()).orElseThrow(
							() -> new RestException(CommonCode.SYSTEM_ERROR, "Payment Authorization Id Invalid")))
					.orElseThrow(() -> new RestException(CommonCode.SYSTEM_ERROR));
			merchant = enableSubmerchant ? coreChannel.getConfig() : null;
			corePromotion = coreChannel.getCorePromotion();
			OrderVO orderVO = new OrderVO();
			BeanUtils.copyProperties(order, orderVO);
			corePromotion.setBean(new TransactionBean(orderVO));
			promotionVOs = promotionService.findPromotions(order, PromotionStatus.LOCKED).stream().map(Promotion::getVO).collect(Collectors.toList());
			corePromotion.setPromotions(promotionVOs);
			corePromotion.getBean().setPromotions(promotionVOs);
			
			AssertUtil.isTrue(payment.getStatus().equals(PaymentStatus.CREATED.name()), "Trạng thái Payment không hợp lệ : " + payment.getStatus());
			commandExecutorService.transactionalExecute(
					paymentCommander.doUpdatePaymentStatus(payment, PaymentStatus.PENDING),
					paymentCommander.doUpdateTransactionStatus(parentTransaction, TransactionStatus.PENDING)
			);
			
			outboxEventFuture = commandExecutorService.supplyAsync(doPersistMpgsPaymentOutboxEvent(payment, ipnResult.getAuthenticationScheme(), CommonUtils.getNumericUUID()));
		} catch (RestException e) {
			logger.error(e.getMessage(), e);
			return socketServiceClient.generateRedirectUrl(
					Optional.ofNullable(coreChannel).flatMap(c -> Optional.of(c.getConfig().isEnablePostPaymentRedirect())).orElse(false) ? order.getBackUrl() : redirectUrl,
					PaymentResultCode.PENDING, 
					"Giao dịch đang được xử lý.", 
					order, 
					parentTransaction.getId(),
					payment.getAmount(), 
					payment.getMethod()
			);
		}
		// @formatter:on

		// @formatter:off - Execute
		try {
			ApprovePaymentResponseDto approvePaymentResponse = approveMpgsPayment(
					MpgsExecuteData.builder()
						.ipnResult(ipnResult)
						.payment(payment)
						.merchant(merchant)
						.cardToken(cardToken)
						.build()
					, coreChannel
			);
			AssertUtil.isTrue(
					approvePaymentResponse.getTransaction().getAmount() == payment.getAmount(),
					ProviderCode.PROVIDER_RESPONSE_ERROR, 
					"Lệch số tiền thanh toán mpgs."
			);
			payment.setTransTime(formatter.parse(approvePaymentResponse.getTimeOfLastUpdate()));
			invoices = executePayment(order, payment, parentTransaction, childTransactions);
		} catch (FailureResultRestException e) {
			logger.error(e.getMessage(), e);
			commandExecutorService.transactionalAsyncExecute(
					promotionVOs.isEmpty() ? Command.skip("Unlock voucher.") : doUnlockVoucher(corePromotion),
					paymentCommander.doUpdatePaymentStatus(payment, PaymentStatus.FAILED),
					paymentCommander.doPersistPayment(payment),
					paymentCommander.doUpdateTransactionStatus(parentTransaction, TransactionStatus.FAILED),
					doDeleteMpgsPaymentOutboxEvent(outboxEventFuture)
			);
			return socketServiceClient.generateRedirectUrl(
					coreChannel.getConfig().isEnablePostPaymentRedirect() ? order.getBackUrl() : redirectUrl, 
					PaymentResultCode.FAILED,
					"Giao dịch thất bại.", 
					order,
					parentTransaction.getId(), 
					payment.getAmount(),
					payment.getMethod()
			);
		} catch (PaymentReviewException e) {
			logger.error(e.getMessage(), e);
			commandExecutorService.transactionalExecute(
					orderCommander.doUpdateOrderStatus(order, OrderStatus.PENDING),
					paymentCommander.doUpdatePaymentStatus(payment, PaymentStatus.PENDING_MPGS),
					paymentCommander.doPersistPayment(payment), 
					paymentCommander.doProcessMoney(parentTransaction),
					paymentCommander.doProcessMoney(childTransactions),
					invoiceCommander.doCreateInvoiceAndTransaction(new ArrayList<>(), parentTransaction, order),
					doDeleteMpgsPaymentOutboxEvent(outboxEventFuture)
			);
			return socketServiceClient.generateRedirectUrl(
					coreChannel.getConfig().isEnablePostPaymentRedirect() ? order.getBackUrl() : redirectUrl, 
							PaymentResultCode.PENDING,
							"Giao dịch đang được xử lý.", 
							order,
							parentTransaction.getId(), 
							payment.getAmount(),
							payment.getMethod()
					);
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
			return socketServiceClient.generateRedirectUrl(
					Optional.ofNullable(coreChannel).flatMap(c -> Optional.of(c.getConfig().isEnablePostPaymentRedirect())).orElse(false) ? order.getBackUrl() : redirectUrl,
					PaymentResultCode.PENDING, 
					"Giao dịch đang được xử lý.", 
					order, 
					parentTransaction.getId(),
					payment.getAmount(), 
					payment.getMethod()
			);
		}
		// @formatter:on

		// @formatter:off - Pay Bill
		commandExecutorService.transactionalAsyncExecute(
				doIpnOrderChannel(coreChannel),
				doDeleteMpgsPaymentOutboxEvent(outboxEventFuture)
		);

		payBill(payment, invoices, corePromotion, coreChannel);
		// @formatter:on

		// @formatter:on
		return socketServiceClient.generateRedirectUrl(
				coreChannel.getConfig().isEnablePostPaymentRedirect() ? order.getReturnUrl() : redirectUrl, PaymentResultCode.OK,
				"Giao dịch thành công.", order, parentTransaction.getId(), payment.getAmount(), payment.getMethod());
	}

	/**
	 * Approve & Xử lý kết quả từ MPGS
	 */
	protected ApprovePaymentResponseDto approveMpgsPayment(MpgsExecuteData executeData, CoreChannel coreChannel) throws Exception {
		// @formatter:off
		AssertUtil.isTrue(
				coreChannel.getAuthenticator().isVerify(
						MpgsSecurityUtil.getSignatureRawData(
								MpgsSecureData.builder()
								.paymentId(executeData.getPayment().getId())
								.authenticationScheme(executeData.getIpnResult().getAuthenticationScheme())
								.channel(coreChannel.getConfig().getChannel())
								.build()
						), 
						executeData.getIpnResult().getSignature())
				,
				new FailureResultRestException(CommonCode.SIGN_INVALID, "Xác thực thanh toán thất bại.")
		);
		AssertUtil.isTrue(
				executeData.getIpnResult().getAuthenticationScheme() == MpgsAuthenticationScheme.SESSION || StringUtils.hasText(executeData.getIpnResult().getCardSecurityCode()),
				new FailureResultRestException(CommonCode.REQUEST_INVALID, "Chưa nhập mã.")
		);
		
		// Retrieve Ipn Result
		switch (Optional.ofNullable(executeData.getIpnResult().getResult()).orElse("")) {
		case "SUCCESS":
			break;
		default:
			throw new FailureResultRestException(ProviderCode.PROVIDER_FAILED_RESULT, "Mpgs Ipn Result : " + Optional.ofNullable(executeData.getIpnResult().getResult()).orElse(""));
		}
		// @formatter:on

		// @formatter:off - Execute
		ApprovePaymentResponseDto approvePaymentResponse = mpgsConnect.approvePayment(
				executeData.getPayment(),
				executeData.getMerchant(), 
				MpgsApprovePaymentCredential.builder()
					.credential(executeData.getIpnResult().getAuthenticationScheme() == MpgsAuthenticationScheme.SESSION ? executeData.getCardToken().getRefId() : coreChannel.getAuthenticator().decrypt(executeData.getCardToken().getToken()))
					.cardSecurityCode(executeData.getIpnResult().getCardSecurityCode())
					.mpgsAuthenticationScheme(executeData.getIpnResult().getAuthenticationScheme())
					.build()
		);
		// @formatter:on

		AssertUtil.notNull(approvePaymentResponse, ProviderCode.PROVIDER_CONNECT_TIMEOUT, "Giao dịch đang được xử lý.");

		switch (Optional.ofNullable(approvePaymentResponse.getResult()).orElseGet(() -> "")) {
		case "SUCCESS":
			// @formatter:off
			Optional.ofNullable(approvePaymentResponse.getRisk())
					.map(RiskDto::getResponse)
					.map(RiskResponseDto::getGatewayCode)
					.filter(StringUtils::hasText)
					.ifPresent(riskCode -> {
						switch (riskCode) {
						case "REJECTED":
							logger.warn("[MPGS] RISK CODE : {}", riskCode);
							throw new FailureResultRestException(ProviderCode.PROVIDER_FAILED_RESULT, "Thanh toán thất bại, hãy thử lại sau.");
						case "REVIEW_REQUIRED":
							logger.warn("[MPGS] RISK CODE : {}", riskCode);
							throw new PaymentReviewException(ProviderCode.PROVIDER_PENDING_RESULT, "Giao dịch đang được xử lý.");
						default:
							break;
						}
					});
			// @formatter:on
			
			return approvePaymentResponse;
		case "FAILURE":
			throw new FailureResultRestException(ProviderCode.PROVIDER_FAILED_RESULT,
					"Thanh toán thất bại, hãy thử lại sau.");
		}
		throw new PendingResultRestException(ProviderCode.PROVIDER_PENDING_RESULT);
	}

	// ------------------- RETRIEVE -------------------

	public void inquiry(MpgsPaymentOutboxData outboxData) throws Exception {
		// @formatter:off - Define
		Payment payment = null;
		Order order = null;
		Transaction parentTransaction = null;
		CoreChannel coreChannel = null;
		CorePromotion corePromotion = null;
		List<PromotionVO> promotionVOs = null;
		List<Invoice> invoices = null;
		// @formatter:on

		// @formatter:off - Init
		payment = paymentService.findById(outboxData.getId());
		order = orderService.findById(payment.getOrderId());
		parentTransaction = transactionService.findById(outboxData.getId());
		coreChannel = coreChannelFactory.createCoreChannel(order.getChannel());
		coreChannel.setOrder(order);
		coreChannel.setTransaction(parentTransaction);
		coreChannel.setPayment(payment);
		corePromotion = coreChannel.getCorePromotion();
		OrderVO orderVO = new OrderVO();
		BeanUtils.copyProperties(order, orderVO);
		corePromotion.setBean(new TransactionBean(orderVO));
		promotionVOs = promotionService.findPromotions(order, PromotionStatus.LOCKED).stream().map(Promotion::getVO).collect(Collectors.toList());
		corePromotion.setPromotions(promotionVOs);
		corePromotion.getBean().setPromotions(promotionVOs);
		// @formatter:on

		// @formatter:off - Validate
		AssertUtil.isTrue(
				payment.getMethod().equals(Method.INTERNATIONAL_CARD.name()),
				"Payment method không hợp lệ : " + payment.getMethod()
		);
		AssertUtil.isTrue(
				payment.getBankCode().equals(JConstants.MPGS.toLowerCase()),
				"Payment bankCode không hợp lệ : " + payment.getBankCode()
		);
		// @formatter:on

		switch (PaymentStatus.valueOf(payment.getStatus())) {
		case PENDING:
			// @formatter:off
			List<Transaction> childTransactions = transactionService.findByParentId(parentTransaction.getId());
			try {
				ApprovePaymentResponseDto retrivePaymentResponse = retrieveMpgsPayment(payment);
				
				Optional.ofNullable(retrivePaymentResponse.getRisk())
					.map(RiskDto::getResponse)
					.map(RiskResponseDto::getGatewayCode)
					.filter(StringUtils::hasText)
					.ifPresent(riskCode -> {
						switch (riskCode) {
						case "REJECTED":
							logger.warn("[MPGS] RISK CODE : {}", riskCode);
							throw new FailureResultRestException(ProviderCode.PROVIDER_FAILED_RESULT, "Thanh toán thất bại, hãy thử lại sau.");
						case "REVIEW_REQUIRED":
							logger.warn("[MPGS] RISK CODE : {}", riskCode);
							throw new PaymentReviewException(ProviderCode.PROVIDER_PENDING_RESULT, "Giao dịch đang được xử lý.");
						default:
							break;
						}
				});
				
				payment.setTransTime(formatter.parse(retrivePaymentResponse.getTimeOfLastUpdate()));
				invoices = executePayment(order, payment, parentTransaction, childTransactions);
			} catch (FailureResultRestException e) {
				logger.error(e.getMessage(), e);
				commandExecutorService.transactionalAsyncExecute(
						promotionVOs.isEmpty() ? Command.skip("Unlock voucher.") : doUnlockVoucher(corePromotion),
						paymentCommander.doUpdateTransactionStatus(parentTransaction, TransactionStatus.FAILED),
						paymentCommander.doUpdatePaymentStatus(payment, PaymentStatus.FAILED)
				);
				return;
			} catch (PaymentReviewException e) {
				commandExecutorService.transactionalExecute(
						orderCommander.doUpdateOrderStatus(order, OrderStatus.PENDING),
						paymentCommander.doUpdatePaymentStatus(payment, PaymentStatus.PENDING_MPGS),
						paymentCommander.doPersistPayment(payment), 
						paymentCommander.doProcessMoney(parentTransaction),
						paymentCommander.doProcessMoney(childTransactions),
						invoiceCommander.doCreateInvoiceAndTransaction(new ArrayList<>(), parentTransaction, order)
				);
				return;
			} catch (Exception e) {
				logger.error(e.getMessage(), e);
				throw e;
			}
			
			payBill(payment, invoices, corePromotion, coreChannel);
			// @formatter:on
		case APPROVED:
			commandExecutorService.execute(doIpnOrderChannel(coreChannel));
			break;
		default:
			throw new RestException(PaymentCode.PAYMENT_STATUS_INVALID, "Trạng thái của payment không hợp lệ : {}",
					payment.getStatus());
		}

	}

	/**
	 * Retrieve & Xử lý kết quả từ MPGS
	 */
	protected ApprovePaymentResponseDto retrieveMpgsPayment(Payment payment) {
		ApprovePaymentResponseDto response = mpgsConnect.retrieveTransaction(payment, payment.getRefId());
		AssertUtil.notNull(response, ProviderCode.PROVIDER_CONNECT_TIMEOUT, "Giao dịch đang được xử lý.");
		// @formatter:on

		switch (response.getResult()) {
		case "SUCCESS":
			// @formatter:off
			AssertUtil.isTrue(
					response.getTransaction().getAmount() == payment.getAmount(),
					ProviderCode.PROVIDER_RESPONSE_ERROR,
					"Lệch số tiền thanh toán."
			);
			return response;
		case "FAILURE":
			logger.warn("Nhà cung cấp trả về kết quả thất bại : {}", response.getResult());
			throw new FailureResultRestException(ProviderCode.PROVIDER_FAILED_RESULT,
					"Mpgs Retrieve Payment Result : " + response.getResult());
			
		default:
			throw new PendingResultRestException(ProviderCode.PROVIDER_PENDING_RESULT,
					"Mpgs Retrieve Payment Result : " + response.getResult());
		}
	}

	// ------------------- FUNCTION -------------------

	/**
	 * Xử lý giao dịch thu tiền & tạo invoices
	 * 
	 * @return List<Invoice> : Kết quả tạo invoice
	 */
	protected List<Invoice> executePayment(Order order, Payment payment, Transaction parentTransaction,
			List<Transaction> childTransactions) throws Exception {
		// @formatter:off
		logger.info("[START] => EXECUTE PAYMENT");
		List<Invoice> invoices = new ArrayList<Invoice>();
		commandExecutorService.transactionalExecute(
				orderCommander.doUpdateOrderStatus(order, OrderStatus.PENDING),
				paymentCommander.doUpdatePaymentStatus(payment, PaymentStatus.APPROVED),
				paymentCommander.doPersistPayment(payment), 
				paymentCommander.doProcessMoney(parentTransaction),
				paymentCommander.doProcessMoney(childTransactions),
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
	 * Persist MpgsPaymentOutboxEvent
	 */
	protected NamedCommand<MpgsPaymentOutboxEvent> doPersistMpgsPaymentOutboxEvent(Payment payment,
			MpgsAuthenticationScheme authenticationScheme, String id) {
		// @formatter:off
		return Command.withName("Persist MpgsPaymentOutboxEvent[" + id + "]").command(() -> {
			try {
				Date date = new Date();
				MpgsPaymentOutboxEvent outboxEvent = new MpgsPaymentOutboxEvent();
				outboxEvent.setId(CommonUtils.getNumericUUID());
				outboxEvent.setTraceId(tracer.currentSpan().context().traceIdString());
				outboxEvent.setData(mapper.writeValueAsString(new MpgsPaymentOutboxData(payment.getId(), authenticationScheme)));
				outboxEvent.setStatus(OutboxEventStatus.PENDING);
				outboxEvent.setCreatedTime(date);
				outboxEvent.setUpdatedTime(date);
				return mpgsPaymentOutboxEventService.save(outboxEvent);
			} catch (Exception e) {
				logger.info(e.getMessage(), e);
				throw new FailureResultRestException(CommonCode.SYSTEM_ERROR, "Persist MpgsPaymentOutboxEvent failed.");
			}
		});
		// @formatter:on
	}

	/**
	 * Update MpgsPaymentOutboxEvent status
	 */
	public NamedCommand<Void> doUpdateMpgsPaymentOutboxEvent(MpgsPaymentOutboxEvent outboxEvent,
			OutboxEventStatus status) {
		// @formatter:off
		return Command.withName("Update MpgsPaymentOutboxEvent[" + outboxEvent.getId() + "] status -> " + status).command(() -> {
			outboxEvent.setUpdatedTime(new Date());
			if (mpgsPaymentOutboxEventService.updateMpgsPaymentOutboxEventStatus(outboxEvent.getId(), status, outboxEvent.getStatus(), outboxEvent.getUpdatedTime()) != 1) {
				logger.error("Update MpgsPaymentOutboxEvent[{}] status failed. Current Status : {}, Incoming Status : {}", outboxEvent.getId(), outboxEvent.getStatus(), status.name());
				throw new RestException(CommonCode.SYSTEM_ERROR, "Cập nhật trạng thái MpgsPaymentOutboxEvent thất bại.");
			}
			outboxEvent.setStatus(status);
			return null;
		});
		// @formatter:on
	}

	/**
	 * Update MpgsPaymentOutboxEvent status
	 */
	private NamedCommand<Void> doDeleteMpgsPaymentOutboxEvent(
			CompletableFuture<MpgsPaymentOutboxEvent> outboxEventFuture) {
		// @formatter:off
		return Command.withName("Delete MpgsPaymentOutboxEvent.").command(() -> {
			MpgsPaymentOutboxEvent outboxEvent = null;
			try {
				outboxEvent = outboxEventFuture.get();
			} catch (Exception e) {
				logger.error("Unable to retrieve MpgsPaymentOutboxEvent Future, skip command.");
				logger.error(e.getMessage(), e);
				return null;
			}
			if (mpgsPaymentOutboxEventService.deleteMpgsPaymentOutboxEvent(outboxEvent.getId()) != 1) {
				logger.error("Delete MpgsPaymentOutboxEvent[{}] failed.", outboxEvent.getId());
				throw new RestException(CommonCode.SYSTEM_ERROR, "Delete MpgsPaymentOutboxEvent thất bại.");
			}
			return null;
		});
		// @formatter:on
	}

	protected NamedCommand<Void> doIpnOrderChannel(CoreChannel channelOrder) {
		// @formatter:off
		return Command.withName("Channel " + channelOrder.getConfig().getChannel() + " ipn.").command(() -> {
			try {
				channelOrder.doIpn();
			} catch (Exception e) {
				logger.info(e.getMessage(), e);
				throw new RestException(CommonCode.SYSTEM_ERROR, "Channel " + channelOrder.getConfig().getChannel() + " ipn xảy ra lỗi.");
			}
			return null;
		});
		// @formatter:on
	}

	protected NamedCommand<Void> doApproveOrderChannel(CoreChannel channelOrder) {
		// @formatter:off
		return Command.withName("Channel " + channelOrder.getConfig().getChannel() + " approve.").command(() -> {
			try {
				channelOrder.doApprove();
			} catch (Exception e) {
				logger.info(e.getMessage(), e);
				throw new RestException(CommonCode.SYSTEM_ERROR, "Channel " + channelOrder.getConfig().getChannel() + " approve xảy ra lỗi.");
			}
			return null;
		});
		// @formatter:on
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
