package vn.paytech.payment.service.facade.payment.napas.execute;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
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
import vn.paytech.payment.common.JConstants.CardTokenStatus;
import vn.paytech.payment.common.JConstants.OrderStatus;
import vn.paytech.payment.common.JConstants.OutboxEventStatus;
import vn.paytech.payment.common.JConstants.PaymentStatus;
import vn.paytech.payment.common.JConstants.PromotionStatus;
import vn.paytech.payment.common.JConstants.TransactionStatus;
import vn.paytech.payment.entity.CardToken;
import vn.paytech.payment.entity.Invoice;
import vn.paytech.payment.entity.NapasPayment;
import vn.paytech.payment.entity.NapasPaymentOutboxEvent;
import vn.paytech.payment.entity.Order;
import vn.paytech.payment.entity.Payment;
import vn.paytech.payment.entity.Promotion;
import vn.paytech.payment.entity.Transaction;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.exception.result.FailureResultRestException;
import vn.paytech.payment.exception.result.PendingResultRestException;
import vn.paytech.payment.io.TransactionBean;
import vn.paytech.payment.io.napas.NapasAuthenticationScheme;
import vn.paytech.payment.io.napas.NapasIpnData;
import vn.paytech.payment.io.napas.NapasIpnRequest;
import vn.paytech.payment.io.napas.NapasRetrieveResponse;
import vn.paytech.payment.io.promotion.PromotionVO;
import vn.paytech.payment.io.token.SavedTokenVO;
import vn.paytech.payment.io.vitapay.OrderVO;
import vn.paytech.payment.outbox.napas.NapasPaymentOutboxData;
import vn.paytech.payment.service.CardTokenService;
import vn.paytech.payment.service.CommandExecutorService;
import vn.paytech.payment.service.NapasPaymentOutboxEventService;
import vn.paytech.payment.service.NapasPaymentService;
import vn.paytech.payment.service.OrderService;
import vn.paytech.payment.service.PaymentService;
import vn.paytech.payment.service.PromotionService;
import vn.paytech.payment.service.TransactionService;
import vn.paytech.payment.service.command.Command;
import vn.paytech.payment.service.command.InvoiceCommander;
import vn.paytech.payment.service.command.NamedCommand;
import vn.paytech.payment.service.command.OrderCommander;
import vn.paytech.payment.service.command.PaymentCommander;
import vn.paytech.payment.service.facade.payment.napas.connect.NapasConnect;
import vn.paytech.payment.service.facade.payment.napas.execute.io.NapasExecuteData;
import vn.paytech.payment.service.promotion.CorePromotion;
import vn.paytech.payment.utils.AssertUtil;
import vn.paytech.payment.utils.CommonUtils;

@RequiredArgsConstructor
@Component
public class NapasPaymentExecutor {

	private static final Logger logger = LoggerFactory.getLogger(NapasPaymentExecutor.class);

	protected final NapasConnect napasConnect;
	protected final OrderService orderService;
	protected final PaymentService paymentService;
	protected final NapasPaymentService napasPaymentService;
	protected final TransactionService transactionService;
	protected final PromotionService promotionService;
	protected final CardTokenService cardTokenService;
	protected final SocketServiceClient socketServiceClient;
	protected final NapasPaymentOutboxEventService napasPaymentOutboxEventService;
	protected final CoreChannelFactory coreChannelFactory;
	protected final ApplicationContext applicationContext;
	protected final CommandExecutorService commandExecutorService;
	protected final OrderCommander orderCommander;
	protected final PaymentCommander paymentCommander;
	protected final InvoiceCommander invoiceCommander;
	protected final ObjectMapper mapper;
	protected final Tracer tracer;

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

	// ------------------- APPROVE -------------------

	/**
	 * Nhận NapasIpnRequest
	 */
	public String execute(NapasIpnRequest ipnRequest) throws Exception {
		Order order = null;
		Payment payment = null;
		NapasPayment napasPayment = null;
		Transaction parentTransaction = null;
		List<Invoice> invoices = null;
		CoreChannel coreChannel = null;
		NapasAuthenticationScheme napasAuthenticationScheme = null;
		NapasIpnData ipnData = null;
		CompletableFuture<NapasPaymentOutboxEvent> outboxEventFuture = null;
		CorePromotion corePromotion = null;
		List<PromotionVO> promotionVOs = null;

		try {
			logger.info("[START] => VERIFY PAYMENT");
			payment = paymentService.findById(ipnRequest.getPaymentId());
			parentTransaction = transactionService.findById(payment.getId());
			napasPayment = napasPaymentService.findById(payment.getId())
					.orElseThrow(() -> new RestException(PaymentCode.PAYMENT_NOT_FOUND));

			// @formatter:off - VERIFY
			AssertUtil.isTrue(payment.getStatus().equals(PaymentStatus.CREATED.name()), "Trạng thái Payment không hợp lệ : " + payment.getStatus());
			commandExecutorService.transactionalExecute(
					paymentCommander.doUpdatePaymentStatus(payment, PaymentStatus.PENDING),
					paymentCommander.doUpdateTransactionStatus(parentTransaction, TransactionStatus.PENDING)
			);
			
			outboxEventFuture = commandExecutorService.supplyAsync(doPersistNapasPaymentOutboxEvent(payment, CommonUtils.getNumericUUID()));
			
			order = orderService.findById(payment.getOrderId());
			coreChannel = coreChannelFactory.createCoreChannel(order.getChannel());
			coreChannel.setOrder(order);
			coreChannel.setTransaction(parentTransaction);
			coreChannel.setPayment(payment);
			napasAuthenticationScheme = NapasAuthenticationScheme.valueOf(ipnRequest.getAuthenticationScheme());
			corePromotion = coreChannel.getCorePromotion();
			OrderVO orderVO = new OrderVO();
			BeanUtils.copyProperties(order, orderVO);
			corePromotion.setBean(new TransactionBean(orderVO));
			promotionVOs = promotionService.findPromotions(order, PromotionStatus.LOCKED).stream().map(Promotion::getVO).collect(Collectors.toList());
			corePromotion.setPromotions(promotionVOs);
			corePromotion.getBean().setPromotions(promotionVOs);
			
			AssertUtil.isTrue(
					!enableSelfVerify || coreChannel.getAuthenticator().isVerify(getSignatureRawData(ipnRequest.getPaymentId(), coreChannel.getConfig().getChannel(), napasAuthenticationScheme), ipnRequest.getSignature()),
					CommonCode.SIGN_INVALID,
					"Chữ ký không hợp lệ"
			);
			ipnData = napasConnect.verifyIpnRequest(ipnRequest, napasPayment);
			// @formatter:on
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
			return socketServiceClient.generateRedirectUrl(
					Optional.ofNullable(coreChannel)
							.flatMap(c -> Optional.of(c.getConfig().isEnablePostPaymentRedirect())).orElse(false)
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
				try {
					if(order.getCustomerId().equals("0911111112") || order.getCustomerPhone().equals("0911111112")) {
						ipnData.getTokenResult().setResult("ERROR");
					}
				} catch (Exception e) {
					logger.error("Giả lập thất bại.");
					logger.error(e.getMessage(), e);
				}
				encryptTokenFuture = commandExecutorService.supplyAsync(doEncryptToken(cardTokenService.findById(payment.getAuthorizationId()).orElse(null), ipnData, coreChannel));
			}
			invoices = executePayment(order, payment, napasPayment, parentTransaction, childTransactions);
			// @formatter:on
		} catch (FailureResultRestException e) {
			logger.error(e.getMessage(), e);
			// @formatter:off - FAILED
			commandExecutorService.transactionalAsyncExecute(
					promotionVOs.isEmpty() ? Command.skip("Unlock voucher.") : doUnlockVoucher(corePromotion),
					paymentCommander.doUpdatePaymentStatus(payment, PaymentStatus.FAILED),
					paymentCommander.doPersistPayment(payment),
					doPersistNapasPayment(napasPayment),
					paymentCommander.doUpdateTransactionStatus(parentTransaction, TransactionStatus.FAILED),
					doDeleteNapasPaymentOutboxEvent(outboxEventFuture)
			);
			// @formatter:on
			return socketServiceClient.generateRedirectUrl(
					coreChannel.getConfig().isEnablePostPaymentRedirect() ? order.getBackUrl() : redirectUrl,
					PaymentResultCode.FAILED, Optional.ofNullable(ipnData.getMessage()).orElse("Giao dịch thất bại."),
					order, parentTransaction.getId(), payment.getAmount(), payment.getMethod(),
					StringUtils.hasText(ipnData.getMessage()));
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
			return socketServiceClient.generateRedirectUrl(
					coreChannel.getConfig().isEnablePostPaymentRedirect() ? order.getBackUrl() : redirectUrl,
					PaymentResultCode.PENDING, "Giao dịch đang được xử lý.", order, parentTransaction.getId(),
					payment.getAmount(), payment.getMethod());
		}

		try {
			CardToken cardToken = encryptTokenFuture.get();
			coreChannel.setToken(cardToken != null ? new SavedTokenVO(cardToken) : null);
		} catch (Exception e) {
			coreChannel.setToken(new SavedTokenVO(false));
			logger.info("Retrive napas token failed.");
			logger.error(e.getMessage(), e);
		}

		// @formatter:off
		commandExecutorService.transactionalAsyncExecute(
				doIpnOrderChannel(coreChannel),
				doDeleteNapasPaymentOutboxEvent(outboxEventFuture)
		);
		// @formatter:on

		// PAY BILL
		payBill(payment, invoices, corePromotion, coreChannel);

		return socketServiceClient.generateRedirectUrl(
				coreChannel.getConfig().isEnablePostPaymentRedirect() ? order.getReturnUrl() : redirectUrl,
				PaymentResultCode.OK, "Giao dịch thành công.", order, parentTransaction.getId(), payment.getAmount(),
				payment.getMethod());
	}

	/**
	 * Tự thanh toán đơn dưới minAmount
	 */
	public void selfExecutePayment(NapasExecuteData executeData) throws Exception {
		// @formatter:off
		List<Invoice> invoices = null;
		CompletableFuture<NapasPaymentOutboxEvent> outboxEventFuture = null;
		
		try {
			executeData.getPayment().setTransTime(new Date());
			invoices = executePayment(
					executeData.getOrder(), 
					executeData.getPayment(),
					executeData.getNapasPayment(), 
					executeData.getParentTransaction(),
					executeData.getMerchantFeeTransaction() != null ? Collections.singletonList(executeData.getMerchantFeeTransaction()) : Collections.emptyList()
			);
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
			throw new FailureResultRestException(CommonCode.SYSTEM_ERROR);
		}
		
		outboxEventFuture = commandExecutorService.supplyAsync(
				doPersistNapasPaymentOutboxEvent(executeData.getPayment(), CommonUtils.getNumericUUID())
		);
		
		commandExecutorService.transactionalAsyncExecute(
				doIpnOrderChannel(executeData.getCoreChannel()),
				doDeleteNapasPaymentOutboxEvent(outboxEventFuture)
		);

		payBill(executeData.getPayment(), invoices, executeData.getCorePromotion(), executeData.getCoreChannel());
		// @formatter:on
	}

	/**
	 * Inquiry lại napas payment pending
	 */
	public void inquiryNapasPayment(NapasPaymentOutboxData outboxData) throws Exception {
		logger.info("[START] => INQUIRY PAYMENT : {}", outboxData.getId());
		// @formatter:off - Define
		Order order = null;
		Transaction parentTransaction = null;
		Payment payment = null;
		NapasPayment napasPayment = null;
		CoreChannel coreChannel = null;
		CorePromotion corePromotion = null;
		// @formatter:on

		// @formatter:off - Init
		payment = paymentService.findById(outboxData.getId());
		napasPayment = napasPaymentService.findById(payment.getId()).orElseThrow(() -> new RestException(PaymentCode.PAYMENT_NOT_FOUND, "Không tìm thấy thông tin giao dịch Napas."));
		parentTransaction = transactionService.findById(payment.getId());
		order = orderService.findById(payment.getOrderId());
		coreChannel = coreChannelFactory.createCoreChannel(order.getChannel());
		coreChannel.setOrder(order);
		coreChannel.setTransaction(parentTransaction);
		coreChannel.setPayment(payment);
		corePromotion = coreChannel.getCorePromotion();
		OrderVO orderVO = new OrderVO();
		BeanUtils.copyProperties(order, orderVO);
		corePromotion.setBean(new TransactionBean(orderVO));
		corePromotion.setRetryUnlockNum(3);
		// @formatter:on

		switch (PaymentStatus.valueOf(payment.getStatus())) {
		case PENDING:
			// @formatter:off - Retrieve Result
			List<Transaction> childTransactions = transactionService.findByParentId(parentTransaction.getId());
			List<PromotionVO> promotionVOs = promotionService.findPromotions(order, PromotionStatus.LOCKED).stream().map(Promotion::getVO).collect(Collectors.toList());
			corePromotion.getBean().setPromotions(promotionVOs);
			corePromotion.setPromotions(promotionVOs);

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
			payBill(payment, invoices, corePromotion, coreChannel);
		case APPROVED:
			commandExecutorService.execute(doIpnOrderChannel(coreChannel));
		default:
			logger.info("Payment[{}] status [{}] -> Done.", payment.getId(), payment.getStatus());
		}
	}

	// ------------------- FUNCTION -------------------

	/**
	 * Xử lý giao dịch thu tiền & tạo invoices
	 * 
	 * @return List<Invoice> : Kết quả tạo invoice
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
			payment.setCardBrand(ipnData.getPaymentResult().getSourceOfFunds().getProvided().getCard().getBrand());
			payment.setCardNumber(ipnData.getPaymentResult().getSourceOfFunds().getProvided().getCard().getBrand());
			payment.setCardScheme(ipnData.getPaymentResult().getSourceOfFunds().getProvided().getCard().getScheme());
			payment.setBankAccountName(
					ipnData.getPaymentResult().getSourceOfFunds().getProvided().getCard().getNameOnCard());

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
			payment.setCardBrand(response.getSourceOfFunds().getProvided().getCard().getBrand());
			payment.setCardNumber(response.getSourceOfFunds().getProvided().getCard().getBrand());
			payment.setCardScheme(response.getSourceOfFunds().getProvided().getCard().getScheme());
			payment.setBankAccountName(response.getSourceOfFunds().getProvided().getCard().getNameOnCard());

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

	protected String getSignatureRawData(String paymentId, String channel,
			NapasAuthenticationScheme authenticationScheme) throws Exception {
		return paymentId + channel + authenticationScheme.name();
	}

	// ------------------- COMMANDS ------------------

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

	protected NamedCommand<Void> doIpnOrderChannel(CoreChannel channelOrder) {
		// @formatter:off
		return Command.withName("Channel " + channelOrder.getConfig().getChannel() + " ipn.").command(() -> {
			try {
				channelOrder.doIpn();
			} catch (Exception e) {
				logger.error(e.getMessage(), e);
				throw new RestException(CommonCode.SYSTEM_ERROR, "Channel " + channelOrder.getConfig().getChannel() + " ipn xảy ra lỗi.");
			}
			return null;
		});
		// @formatter:on
	}

	protected NamedCommand<CardToken> doEncryptToken(
	// @formatter:off
			CardToken cardToken, 
			NapasIpnData ipnData, 
			CoreChannel coreChannel) {
		return Command.withName("Encypt and save token napas").command(() -> {
			try {
				switch (ipnData.getTokenResult().getResult()) {
				case "SUCCESS":
					break;
				default:
					logger.warn("TokenResult[{}] => Skip save token.", ipnData.getTokenResult().getResult());
					throw new RestException(ProviderCode.PROVIDER_FAILED_RESULT, "Napas token result : " + ipnData.getTokenResult().getResult());
				}
				cardToken.setToken(coreChannel.getAuthenticator().encrypt(ipnData.getTokenResult().getToken()));
				cardToken.setMerchantToken(coreChannel.getAuthenticator().encrypt(cardToken.getId()));
				cardToken.setStatus(CardTokenStatus.LINKED);
				cardToken.setUpdateDate(new Date());
				cardToken.setCardNumber(ipnData.getTokenResult().getCard().getNumber());
				cardToken.setBankAccountName(ipnData.getTokenResult().getCard().getNameOnCard());
				cardToken.setCardScheme(ipnData.getTokenResult().getCard().getScheme());
				cardToken.setCardBrand(ipnData.getTokenResult().getCard().getBrand());
				cardToken.setBankCode(cardToken.getCardBrand());
				cardTokenService.save(cardToken);
				return cardToken;
			} catch (RestException e) {
				throw e;
			} catch (Exception e) {
				logger.error(e.getMessage(), e);
				throw new RestException(CommonCode.SYSTEM_ERROR, "Không thể mã hóa và save token napas.");
			}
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
