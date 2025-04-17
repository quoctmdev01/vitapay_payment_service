package vn.paytech.payment.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import javax.annotation.PostConstruct;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import lombok.RequiredArgsConstructor;
import vn.paytech.payment.channel.CoreChannel;
import vn.paytech.payment.channel.CoreChannelFactory;
import vn.paytech.payment.client.SocketServiceClient;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JCode.OrderCode;
import vn.paytech.payment.common.JCode.PaymentResultCode;
import vn.paytech.payment.common.JConstants.FeeType;
import vn.paytech.payment.common.JConstants.Method;
import vn.paytech.payment.common.JConstants.OrderStatus;
import vn.paytech.payment.common.JConstants.PaymentStatus;
import vn.paytech.payment.common.JConstants.TransactionRefundType;
import vn.paytech.payment.common.JConstants.TransactionStatus;
import vn.paytech.payment.common.JConstants.TransactionType;
import vn.paytech.payment.common.JConstants.TransferType;
import vn.paytech.payment.core.common.MixInMapper;
import vn.paytech.payment.core.handler.PaymentMethodHandler;
import vn.paytech.payment.core.handler.PaymentMethodHandlingManager;
import vn.paytech.payment.core.handler.PaymentProvider;
import vn.paytech.payment.core.operation.PaymentOperation;
import vn.paytech.payment.core.operation.action.ActionType;
import vn.paytech.payment.core.operation.action.NextAction;
import vn.paytech.payment.core.operation.data.PaymentOperationData;
import vn.paytech.payment.core.operation.inoperative.InoperativeType;
import vn.paytech.payment.core.payment_method.PaymentMethod;
import vn.paytech.payment.core.payment_option.PaymentOption;
import vn.paytech.payment.entity.Invoice;
import vn.paytech.payment.entity.Order;
import vn.paytech.payment.entity.Payment;
import vn.paytech.payment.entity.Transaction;
import vn.paytech.payment.entity.User;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.io.attempt.PaymentAttemptResponse;
import vn.paytech.payment.io.token.SavedTokenVO;
import vn.paytech.payment.security.OrderRequestAuthenticatorService;
import vn.paytech.payment.service.OrderService;
import vn.paytech.payment.service.PaymentService;
import vn.paytech.payment.service.TransactionService;
import vn.paytech.payment.service.UserService;
import vn.paytech.payment.service.command.Commands;
import vn.paytech.payment.service.command.NamedCommand;
import vn.paytech.payment.service.command.executor.service.CommandExecutorService;
import vn.paytech.payment.service.commander.InvoiceCommander;
import vn.paytech.payment.service.commander.OrderCommander;
import vn.paytech.payment.service.commander.PaymentCommander;
import vn.paytech.payment.service.facade.fee.PaymentFeeFacade;
import vn.paytech.payment.service.facade.fee.io.CalculateFeeData;
import vn.paytech.payment.service.facade.refund.RefundFacade;
import vn.paytech.payment.service.facade.refund.valueobj.RefundRequest;
import vn.paytech.payment.service.promotion.CorePromotion;
import vn.paytech.payment.utils.AssertUtil;
import vn.paytech.payment.utils.CommonUtils;

@Component
@RequiredArgsConstructor
public class PaymentProcessManager {

	private static final Logger logger = LoggerFactory.getLogger(PaymentProcessManager.class);

	protected final OrderService orderService;
	protected final PaymentService paymentService;
	protected final TransactionService transactionService;
	protected final UserService userService;
	protected final CoreChannelFactory coreChannelFactory;
	protected final PaymentFeeFacade paymentFeeFacade;
	protected final RefundFacade refundFacade;
	protected final OrderRequestAuthenticatorService orderRequestAuthenticatorService;
	protected final SocketServiceClient socketServiceClient;
	protected final PaymentMethodHandlingManager paymentMethodHandlingManager;

	protected final CommandExecutorService commandExecutorService;
	protected final PaymentCommander paymentCommander;
	protected final InvoiceCommander invoiceCommander;
	protected final OrderCommander orderCommander;
	protected final MixInMapper mixinMapper;

	@Value("${payment.core.retryableTime:300000}")
	protected long DEFAULT_RETRYABLE_TIME;

	protected Map<PaymentProvider, User> providerAccounts;

	// ----------------- CORE API -----------------

	@PostConstruct
	protected void init() {
		providerAccounts = Arrays.stream(PaymentProvider.values())
				.collect(Collectors.toMap(Function.identity(),
						provider -> userService.findByUserName(provider.name().toLowerCase())
								.orElseThrow(() -> new RestException(CommonCode.SYSTEM_ERROR,
										"Không tìm thấy tài khoản " + provider.name()))));
	}

	/**
	 * <p>
	 * Thực hiện giao dịch
	 * </p>
	 * 
	 * @param orderId       - Mã đơn hàng
	 * @param orderKey      - Key đơn hàng
	 * @param paymentMethod - Phương thức thanh toán
	 * @param paymentOption - Tùy chọn thanh toán
	 */
	public PaymentAttemptResponse attempt(String orderId, String orderKey, PaymentMethod paymentMethod,
			PaymentOption paymentOption) {
		// @formatter:off
		logger.info("[PaymentProcessManager] Init Payment : Order[{}] PaymentMethod[{}] PaymentOption[{}]", orderId, mixinMapper.apply(paymentMethod), mixinMapper.apply(paymentOption));
		final Order order = orderService.findById(orderId);
		final CoreChannel merchantChannel = coreChannelFactory.createCoreChannel(order);
		final User channelAccount = userService.findByUserName(order.getChannel().toUpperCase()).orElseThrow(() -> new RestException(CommonCode.REQUEST_INVALID));
		final Long discountAmount = merchantChannel.getCorePromotion().calculatePromotionAmount();
		final CalculateFeeData calculatePaymentFee = paymentFeeFacade.calculateFee(order.getAmount(), discountAmount, paymentMethod.getMethod(), order.getChannel());
		final PaymentProvider paymentProvider = paymentMethodHandlingManager.getPaymentProvider(calculatePaymentFee, paymentMethod, paymentOption, merchantChannel);
		final User providerAccount = providerAccounts.get(paymentProvider);
		orderRequestAuthenticatorService.validateRequest(order, orderKey);
		AssertUtil.isTrue(
				OrderStatus.valueOf(order.getStatus()) == OrderStatus.CREATED,
				OrderCode.ORDER_STATUS_INVALID
		);

		final Date date = new Date();
		final Transaction transaction = createTransaction(order, calculatePaymentFee, providerAccount, date);
		final Transaction merchantFeeTransaction = createFeeTransaction(order, transaction, calculatePaymentFee, channelAccount, date);
		
		commandExecutorService.transactional().execute(
				paymentCommander.doPersist(transaction), 
				Commands.withName ("Set Id Payment & Merchant Fee Transaction").command(() -> {
					Optional.ofNullable(merchantFeeTransaction).ifPresent(trans -> trans.setParentId(transaction.getId()));
					return null;
				}), 
				Optional.ofNullable(merchantFeeTransaction).map(paymentCommander::doPersist).orElse(Commands.skip("Persist Merchant Fee Transaction"))
		);
		
		PaymentOperation<PaymentOperationData> paymentOperation = paymentMethodHandlingManager.getPaymentMethodHandler(paymentMethod.getMethod(), paymentProvider)
			.attempt(transaction.getId(), calculatePaymentFee.getPaymentAmount(), order, paymentMethod, paymentOption, merchantChannel);
		setUpRetry(transaction, paymentOperation.getRetryableTime());
		
		logger.info("[PaymentProcessManager] Attempt Payment : Order[{}] Result[{}]", order.getId(), mixinMapper.apply(paymentOperation));
		switch (paymentOperation.getResult()) {
		case REQUIRES_ACTION:
			transaction.setBankCode(paymentOperation.getData().getPayment().getBankCode());
			Optional.ofNullable(merchantFeeTransaction).ifPresent(m -> m.setBankCode(transaction.getBankCode()));
			
			commandExecutorService.transactional().execute(
					paymentCommander.doPersist(transaction),
					merchantFeeTransaction != null ? paymentCommander.doPersist(merchantFeeTransaction) : Commands.skip("Persist Merchant Fee Transaction")
			);
			
			PaymentAttemptResponse response = new PaymentAttemptResponse();
			response.setId(paymentOperation.getData().getPayment().getId());
			response.setAmount(paymentOperation.getData().getPayment().getAmount());
			response.setNextAction(paymentOperation.getNextAction());
			
			switch (paymentOperation.getNextAction().getType()) {
			case FORM_AWAIT_AUTHORIZATION:
			case REDIRECT_TO_URL:
				return PaymentAttemptResponse.builder()
						.id(paymentOperation.getData().getPayment().getId())
						.amount(paymentOperation.getData().getPayment().getAmount())
						.nextAction(paymentOperation.getNextAction())
						.build();
			default:
				throw new RestException(CommonCode.FEATURE_NOT_AVAILABLE);
			}
		case APPROVED:
			String viewUrl = result(transaction.getId(), () -> paymentOperation, paymentOption);
			return PaymentAttemptResponse.builder()
					.id(paymentOperation.getData().getPayment().getId())
					.amount(paymentOperation.getData().getPayment().getAmount())
					.nextAction(NextAction.builder().type(ActionType.REDIRECT_TO_URL).url(viewUrl).build())
					.build();
		case SUCCEEDED:
			String resultUrl = handle(transaction.getId(), () -> paymentOperation, paymentOption);
			return PaymentAttemptResponse.builder()
					.id(paymentOperation.getData().getPayment().getId())
					.amount(paymentOperation.getData().getPayment().getAmount())
					.nextAction(NextAction.builder().type(ActionType.REDIRECT_TO_URL).url(resultUrl).build())
					.build();
		case FAILED:
			commandExecutorService.transactional().execute(paymentCommander.doUpdateTransactionStatus(transaction, TransactionStatus.FAILED));
		default:
			throw Optional.ofNullable(paymentOperation.getError()).orElseGet(() -> new RestException(CommonCode.FEATURE_NOT_AVAILABLE));
		}
		// @formatter:on
	}

	/**
	 * Nhận kết quả và xử lý giao dịch
	 * 
	 * @return Payment Result Url
	 */
	public String handle(String id, Supplier<PaymentOperation<? extends PaymentOperationData>> approveRequest,
			PaymentOption paymentOption) {
		// @formatter:off
		CoreChannel merchantChannel = null;
		Order order = null;
		String result = null;
		PaymentOperation<? extends PaymentOperationData> operation = null;
		try {
			final Transaction transaction = transactionService.findById(id);
			final List<Transaction> childTransactions = transactionService.findByParentId(transaction.getId());
			order = orderService.findById(transaction.getRefId());
			merchantChannel = coreChannelFactory.createCoreChannel(order);
			merchantChannel.setTransaction(transaction);
			merchantChannel.setOrder(order);
			
			// Kiểm tra trạng thái Transaction
			switch (TransactionStatus.valueOf(transaction.getStatus())) {
			case APPROVED:
				result = socketServiceClient.generateRedirectUrl(merchantChannel, PaymentResultCode.OK, PaymentResultCode.OK.getDescription());
				return result;
			case FAILED:
				result = socketServiceClient.generateRedirectUrl(merchantChannel, PaymentResultCode.FAILED, PaymentResultCode.FAILED.getDescription());
				return result;
			case CREATED:
				setUpRetry(transaction, null);
			case AUTHORIZING:
				break;
			default:
				result = socketServiceClient.generateRedirectUrl(merchantChannel, PaymentResultCode.PENDING, PaymentResultCode.PENDING.getDescription());
				return result;
			}
			
			// Capture Payment Amount
			operation = approveRequest.get();
			
			merchantChannel.setPayment(operation.getData().getPayment());
			merchantChannel.setToken(Optional.ofNullable(operation.getData()).map(PaymentOperationData::getToken).map(SavedTokenVO::new).orElse(null));
			
			// Process Transaction
			logger.info("[PaymentProcessManager] Handler Payment : Order[{}] Result[{}]", order.getId(), mixinMapper.apply(operation));
			switch (operation.getResult()) {
				case SUCCEEDED:
					List<Invoice> invoices = executePayment(order, transaction, childTransactions);
					payout(order, operation.getData().getPayment(), invoices, merchantChannel);
					break;
				case INOPERATIVE:
					logger.warn("[Inoperative] : {}", operation.getInoperativeType().name());
					executeInoperativePayment(operation.getData().getPayment(), operation.getInoperativeType(), order, transaction, merchantChannel);
					break;
				case FAILED:
					commandExecutorService.transactional().execute(
						doUnlockVoucher(merchantChannel),
						paymentCommander.doUpdateTransactionStatus(transaction, TransactionStatus.FAILED)
					);
					break;
				default:
					break;
			}
			result = getPaymentResultView(operation, merchantChannel);
			return result;
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
			result = socketServiceClient.generateRedirectUrl(merchantChannel, PaymentResultCode.PENDING, PaymentResultCode.PENDING.getDescription());
			return result;
		} finally {
   			commandExecutorService
				.conditional(order != null && paymentOption.isAutoRedirect())
				.asynchronous()
				.execute(doRedirectClient(result, order));
   			Optional.ofNullable(operation).map(PaymentOperation::getError).ifPresent(e -> {
   				throw e;
   			});
		}
		// @formatter:on
	}

	/**
	 * Nhận redirect chuyển hướng và show kết quả giao dịch
	 * 
	 * @return Payment Result Url
	 */
	public String result(String id, Supplier<PaymentOperation<? extends PaymentOperationData>> resultRequest,
			PaymentOption paymentOption) {
		// @formatter:off
		logger.info("[PaymentProcessManager] View Result : Payment[{}]", id);
		CoreChannel merchantChannel = null;
		Order order = null;
		String result = null;
		PaymentOperation<? extends PaymentOperationData> operation = null;
		
		try {
			final Transaction transaction = transactionService.findById(id);
			order = orderService.findById(transaction.getRefId());
			merchantChannel = coreChannelFactory.createCoreChannel(order);
			merchantChannel.setTransaction(transaction);
			merchantChannel.setOrder(order);
			operation = resultRequest.get();
			merchantChannel.setPayment(operation.getData().getPayment());
			result = getPaymentResultView(operation, merchantChannel);
			return result;
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
			result = socketServiceClient.generateRedirectUrl(merchantChannel, PaymentResultCode.PENDING, Optional.ofNullable(operation).map(PaymentOperation::getDescription).orElse(PaymentResultCode.PENDING.getDescription()), Optional.ofNullable(operation).map(PaymentOperation::getDescription).map(StringUtils::hasText).orElse(false));
			return result;
		} finally {
   			commandExecutorService
				.conditional(order != null && paymentOption.isAutoRedirect())
				.asynchronous()
				.execute(doRedirectClient(result, order));
   			Optional.ofNullable(operation).map(PaymentOperation::getError).ifPresent(e -> {
   				throw e;
   			});
		}
		// @formatter:on
	}

	public String getPaymentResultView(PaymentOperation<? extends PaymentOperationData> operation,
			CoreChannel merchantChannel) {
		// @formatter:off
		switch (operation.getResult()) {
		case SUCCEEDED:
			return socketServiceClient.generateRedirectUrl(merchantChannel, PaymentResultCode.OK, PaymentResultCode.OK.getDescription());
		case INOPERATIVE:
			switch (operation.getInoperativeType()) {
			case DUPLICATE_PAYMENT:
				return socketServiceClient.generateRedirectUrl(merchantChannel, PaymentResultCode.OK, PaymentResultCode.OK.getDescription());
			case AMOUNT_INVALID:
				return socketServiceClient.generateRedirectUrl(merchantChannel, PaymentResultCode.AMOUNT_INVALID, operation.getInoperativeType().getDescription());
			default:
				return socketServiceClient.generateRedirectUrl(merchantChannel, PaymentResultCode.FAILED, operation.getInoperativeType().getDescription());
			}
		case FAILED:
		case INVALID:
			return socketServiceClient.generateRedirectUrl(merchantChannel, PaymentResultCode.FAILED,
					Optional.ofNullable(operation)
						.map(PaymentOperation::getDescription)
						.orElse(PaymentResultCode.FAILED.getDescription()),
					Optional.ofNullable(operation)
						.map(PaymentOperation::getDescription)
						.map(StringUtils::hasText)
						.orElse(false));
		default:
			return socketServiceClient.generateRedirectUrl(merchantChannel, PaymentResultCode.PENDING,
					Optional.ofNullable(operation)
						.map(PaymentOperation::getDescription)
						.orElse(PaymentResultCode.PENDING.getDescription()),
					Optional.ofNullable(operation)
						.map(PaymentOperation::getDescription)
						.map(StringUtils::hasText)
						.orElse(false));
		}
		// @formatter:on
	}

	/**
	 * Truy vấn lại kết quả giao dịch
	 * 
	 * @return Payment Result Url
	 */
	public String retrieve(String id) {
		// @formatter:off
		logger.info("[PaymentProcessManager] Retrieve : Payment[{}]", id);
		final Payment payment = paymentService.findById(id);
		final PaymentMethodHandler<?, ?> paymentMethodHandler = paymentMethodHandlingManager.getPaymentMethodHandler(Method.valueOf(payment.getMethod()), PaymentProvider.valueOf(payment.getProvider()));
		return handle(id, () -> paymentMethodHandler.retrieve(payment), PaymentOption.builder().build());
		// @formatter:on
	}

	// ----------------- FUNCTION -----------------

	/**
	 * Chuyển trạng thái Transaction sang Retryable Status & thêm reloadTime
	 */
	protected void setUpRetry(Transaction transaction, Long retryableValue) {
		// @formatter:off
		Date retryableTime = new Date(new Date().getTime() + Optional.ofNullable(retryableValue).orElse(DEFAULT_RETRYABLE_TIME));
		transaction.setRetryableTime(retryableTime);
		commandExecutorService.transactional().execute(
			paymentCommander.doPersist(transaction)
		);
		// @formatter:on
	}

	/**
	 * Xử lý giao dịch thu tiền & thu phí
	 * 
	 * @return List<Invoice> : Kết quả tạo invoices
	 */
	protected List<Invoice> executePayment(Order order, Transaction transaction, List<Transaction> childTransactions) {
		// @formatter:off
		List<Invoice> invoices = new ArrayList<Invoice>();
		commandExecutorService.transactional().execute(
			Commands.withName("Execute Transaction").compose(
				paymentCommander.doProcessMoney(transaction),
				paymentCommander.doPersist(transaction),
				paymentCommander.doProcessMoney(childTransactions),
				paymentCommander.doPersist(childTransactions),
				invoiceCommander.doCreateInvoiceAndTransaction(invoices, transaction, order)
		));
		return invoices;
		// @formatter:on
	}

	/**
	 * Xử lý giao dịch không hợp lệ
	 */
	protected List<Invoice> executeInoperativePayment(Payment inoperativePayment, InoperativeType inoperativeType,
			Order order, Transaction transaction, CoreChannel merchantChannel) {
		// @formatter:off
		Date date = new Date();
		Transaction invalidTransaction = new Transaction();
		BeanUtils.copyProperties(transaction, invalidTransaction, "id", "amount", "fee", "status", "createDate", "updateDate");

		invalidTransaction.setAmount(inoperativePayment.getAmount());
		invalidTransaction.setFee(0l);
		invalidTransaction.setStatus(TransactionStatus.PENDING);
		invalidTransaction.setNote(inoperativeType.getDescription());
		invalidTransaction.setCreateDate(date);
		invalidTransaction.setUpdateDate(date);
		
		List<Invoice> invoices = new ArrayList<Invoice>();
		commandExecutorService.transactional().execute(
				paymentCommander.doPersist(invalidTransaction),
				Commands.withName("Set Payment Id With Transaction.").command(() -> {
					inoperativePayment.setId(invalidTransaction.getId());
					return null;
				}),
				paymentCommander.doPersist(inoperativePayment),
				invoiceCommander.doCreateInvoiceAndTransaction(invoices, invalidTransaction, order),
				paymentCommander.doProcessMoney(invalidTransaction)
		);
		
		commandExecutorService.asynchronous().execute(
				doCreateRequestRefund(invalidTransaction, order, merchantChannel)
		);
		return invoices;
		// @formatter:on
	}

	/**
	 * Trả sản phẩm merchat & ipn
	 */
	public void payout(Order order, Payment payment, List<Invoice> invoices, CoreChannel merchantChannel) {
		// @formatter:off
		if (order.getAvailableOn().before(new Date())) {
			logger.warn("[PAYOUT] Overdue");
			commandExecutorService.transactional().execute(paymentCommander.doUpdatePaymentStatus(payment, PaymentStatus.OVERDUE));
			return;
		}
		logger.info("[PAYOUT] Start");
		commandExecutorService.transactional().execute(orderCommander.doUpdateOrderStatus(order, OrderStatus.PENDING));
		commandExecutorService.execute(
				invoiceCommander.doApproveInvoices(invoices, payment)
		);
		
		commandExecutorService.asynchronous().execute(
				doIpn(merchantChannel)
		);
		// @formatter:on
	}

	/**
	 * Khởi tạo giao dịch thu tiền
	 */
	protected Transaction createTransaction(Order order, CalculateFeeData calculatePaymentFee, User fromUser,
			Date date) {
		// @formatter:off
		Transaction parentTransaction = new Transaction();
		parentTransaction.setFromUserId(fromUser.getId());
		parentTransaction.setStatus(TransactionStatus.CREATED);
		parentTransaction.setToUserId(99l);
		parentTransaction.setAmount(order.getAmount());
		parentTransaction.setFee(calculatePaymentFee.getUserFee());
		parentTransaction.setFeeType(Optional.ofNullable(calculatePaymentFee.getUserFee()).filter(fee -> fee > 0).map(fee -> FeeType.SENDER).orElse(FeeType.FREE).name());
		parentTransaction.setDiscount(calculatePaymentFee.getDiscount());
		parentTransaction.setType(TransactionType.PAYMENT.name());
		parentTransaction.setMethod(calculatePaymentFee.getMethod().name());
		parentTransaction.setTransferType(TransferType.INSTANT.name());
		parentTransaction.setChannel(order.getChannel());
		parentTransaction.setRefId(order.getId());
		parentTransaction.setCreateDate(date);
		parentTransaction.setUpdateDate(date);
		parentTransaction.setVerifyCount(0);
		return parentTransaction;
		// @formatter:on
	}

	/**
	 * Khởi tạo giao dịch thu phí
	 */
	protected Transaction createFeeTransaction(Order order, Transaction parentTransaction,
			CalculateFeeData calculatePaymentFee, User channelUser, Date date) {
		if (calculatePaymentFee.getMerchantFee() == 0) {
			return null;
		}
		Transaction transaction = new Transaction();
		transaction.setFromUserId(channelUser.getId());
		transaction.setStatus(TransactionStatus.CREATED);
		transaction.setToUserId(99l);
		transaction.setChannel(order.getChannel());
		transaction.setAmount(calculatePaymentFee.getMerchantFee());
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

	// ----------------- COMMAND -----------------

	/**
	 * Ipn merchant
	 */
	protected NamedCommand<Void> doIpn(CoreChannel channelOrder) {
		// @formatter:off
		return Commands.withName("Channel " + channelOrder.getConfig().getChannel() + " ipn.").command(() -> {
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

	/**
	 * Chuyển hướng user
	 */
	protected NamedCommand<Void> doRedirectClient(String url, Order order) {
		// @formatter:off
		return Commands.withName("Redirect User Via Socket.").command(() -> {
			socketServiceClient.redirectUser(url, order);
			return null;
		});
		// @formatter:on
	}

	/**
	 * Unlock voucher
	 */
	protected NamedCommand<?> doUnlockVoucher(CoreChannel coreChannel) {
		// @formatter:off
		return Optional.ofNullable(coreChannel)
					.map(CoreChannel::getCorePromotion)
					.map(CorePromotion::getPromotions)
					.map(List::isEmpty)
					.map(x -> !x)
					.orElse(false) ? 
			Commands.withName("Unlock Vouchers : Size[" + coreChannel.getCorePromotion().getPromotions().size() + "]").command(() -> {
				try {
					coreChannel.getCorePromotion().doUnlock();
				} catch (Exception e) {
					logger.error(e.getMessage(), e);
					throw new RestException(CommonCode.SYSTEM_ERROR, "Có lỗi xảy ra khi unlock promotion.");
				}
				return null;
			}) : Commands.skip("Unlock Vouchers");
		// @formatter:on
	}

	/**
	 * Tạo refund request
	 */
	private NamedCommand<Void> doCreateRequestRefund(Transaction transaction, Order order, CoreChannel coreChannel) {
		// @formatter:off
		return Commands.withName("Request Refund Tự Động.").command(() -> {
			refundFacade.requestRefundTransaction(new RefundRequest(CommonUtils.getNumericUUID(), transaction.getId(), transaction.getAmount(), TransactionRefundType.REFUND_ONLY.name(), null, 99, null, null, transaction.getNote()), coreChannel);
//			refundFacade.confirmRefundTransaction(new RefundRequest(refundRequest.getRefId()), coreChannel);
			return null;
		});
		// @formatter:on
	}

}
