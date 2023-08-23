package vn.paytech.payment.service.facade;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import javax.validation.ConstraintViolation;
import javax.validation.Validator;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.IncorrectResultSizeDataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import vn.paytech.payment.client.EMoneyServiceClient;
import vn.paytech.payment.client.InvoiceServiceClient;
import vn.paytech.payment.client.PaymentServiceClient;
import vn.paytech.payment.common.Command;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JCode.ProviderCode;
import vn.paytech.payment.common.JCode.TransactionCode;
import vn.paytech.payment.common.JCode.WalletCode;
import vn.paytech.payment.common.JConstants.FeeType;
import vn.paytech.payment.common.JConstants.TransactionRefundStatus;
import vn.paytech.payment.common.JConstants.TransactionRefundType;
import vn.paytech.payment.common.JConstants.TransactionStatus;
import vn.paytech.payment.common.JConstants.TransactionType;
import vn.paytech.payment.common.JConstants.TransferType;
import vn.paytech.payment.entity.Order;
import vn.paytech.payment.entity.Payment;
import vn.paytech.payment.entity.Transaction;
import vn.paytech.payment.entity.TransactionRefundRequest;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.exception.result.FailedResultRestException;
import vn.paytech.payment.exception.result.PendingResultRestException;
import vn.paytech.payment.io.Rest;
import vn.paytech.payment.io.TemplateSettingVO;
import vn.paytech.payment.io.TransactionCreateRequest;
import vn.paytech.payment.io.emoney.RefundVAResponse;
import vn.paytech.payment.io.vitapay.ConfirmRefundTransactionRequest;
import vn.paytech.payment.io.vitapay.CreateRefundTransactionRequest;
import vn.paytech.payment.io.vitapay.ExecuteRefundTransactionRequest;
import vn.paytech.payment.service.OrderService;
import vn.paytech.payment.service.PaymentService;
import vn.paytech.payment.service.TransactionRefundRequestService;
import vn.paytech.payment.service.TransactionService;
import vn.paytech.payment.service.TransactionalExecutorService;
import vn.paytech.payment.service.WalletService;
import vn.paytech.payment.utils.CommonUtils;

/**
 * Facade phuc vu transaction
 */
@Service
public class TransactionRefundFacade {

	private static final Logger logger = LoggerFactory.getLogger(TransactionRefundFacade.class);

	@Autowired
	private TransactionService transactionService;

	@Autowired
	private OrderService orderService;

	@Autowired
	private WalletService walletService;

	@Autowired
	private TransactionRefundRequestService transactionRefundRequestService;

	@Autowired
	private PaymentService paymentService;

	@Autowired
	private TransactionalExecutorService transactionalExecutorService;

	@Autowired
	private PaymentServiceClient paymentServiceClient;

	@Autowired
	private InvoiceServiceClient invoiceServiceClient;

	@Autowired
	private EMoneyServiceClient emoneyServiceClient;

	@Autowired
	private Validator validator;

	// --------------------------------------------------
	/**
	 * Khởi tạo TransactionRefundRequest
	 */
	public TransactionRefundRequest requestRefundTransaction(CreateRefundTransactionRequest createRequest)
			throws Exception {
		// Validate
		Set<ConstraintViolation<CreateRefundTransactionRequest>> violations = validator.validate(createRequest);
		if (!violations.isEmpty()) {
			String errorsMsg = violations.stream().map(ConstraintViolation<CreateRefundTransactionRequest>::getMessage)
					.collect(Collectors.joining(", "));
			logger.error("Lỗi khi validate redownload DownloadSoftpinResponse : " + errorsMsg);
			throw new RestException(CommonCode.REQUEST_INVALID, errorsMsg);
		}

		logger.info("Checking transaction.");
		Transaction parentTransaction = transactionService.findById(createRequest.getTransactionId());
		if (!parentTransaction.getStatus().equals(TransactionStatus.APPROVED.name())) {
			throw new RestException(TransactionCode.TRANSACTION_STATUS_INVALID,
					"Trạng thái của giao dịch không hợp lệ.");
		}
		if (StringUtils.hasText(parentTransaction.getParentId())) {
			throw new RestException(CommonCode.REQUEST_INVALID, "Giao dịch không phải là giao dịch cha.");
		}

		long amount = createRequest.getAmount() == null ? parentTransaction.getAmount()
				: createRequest.getAmount().longValue();

		if (amount <= 0 || amount > parentTransaction.getAmount()) {
			logger.error("Transaction amount không hợp lệ : {}", amount);
			throw new RestException(CommonCode.REQUEST_INVALID, "Transaction amount không hợp lệ.");
		}

		if (createRequest.getTransactionRefundType() == TransactionRefundType.REVERT) {
			try {
				transactionService.findTransaction(parentTransaction.getId(), TransactionType.PAYMENT, null)
						.orElseThrow(() -> new RestException(TransactionCode.TRANSACTION_NOT_FOUND,
								"Không tìm thấy child transaction"));
			} catch (IncorrectResultSizeDataAccessException e) {
				logger.info(e.getMessage(), e);
				throw new RestException(CommonCode.REQUEST_INVALID, "Không hỗ trợ hủy hóa đơn nhiều kỳ.");
			} catch (Exception e) {
				throw e;
			}
		}

		logger.info("Checking order.");
		Order order = orderService.findById(parentTransaction.getRefId());

//		if (order.getStatus().equals(OrderStatus.APPROVED.name())) {
//			throw new RestException(CommonCode.REQUEST_INVALID, "Order status không hợp lệ.");
//		}

		// Tạo transaction refund request entity
		Date date = new Date();
		TransactionRefundRequest refundRequest = new TransactionRefundRequest();

		refundRequest.setId(CommonUtils.getNumericUUID());
		refundRequest.setTransactionId(createRequest.getTransactionId());
//		refundRequest.setRefId(emoneyPrefixQrcode + CommonUtils.getNumericUUID());
		refundRequest.setStatus(TransactionRefundStatus.CREATED);
		refundRequest.setAmount(amount);
		refundRequest.setType(createRequest.getTransactionRefundType());
		refundRequest.setRefundType(createRequest.getRefundType());
		refundRequest.setAccountId(createRequest.getAccountId());
		refundRequest.setNote(createRequest.getDescription());
		refundRequest.setRequestUserId(createRequest.getRequestUserId());
		refundRequest.setRequestUserName(createRequest.getRequestUserName());
		refundRequest.setCreatedTime(date);
		refundRequest.setUpdatedTime(date);

		List<Transaction> refundFeeTransactions = getRefundTransaction(refundRequest, parentTransaction, order,
				refundRequest.getAmount());

		if (refundFeeTransactions == null || refundFeeTransactions.isEmpty()) {
			throw new RestException(CommonCode.SYSTEM_ERROR, "Không thể lấy giao dịch thu và hoàn phí.");
		}

		refundRequest.setRefundFeeTransactions(refundFeeTransactions);
		logger.info("Đã tạo xong transaction thu phí hoàn.");

		logger.info("Đang tiến hành khởi tạo.");
		// @formatter:off
		transactionalExecutorService.transactionalExecute(
				// Check không có yêu cầu nào active
				doCheckActiveRefundRequest(refundRequest.getTransactionId()),
				// Check số tiền đã hoàn không vượt quá tổng tiền
				doCheckAmountRefundedRequest(refundRequest, parentTransaction),
				// Tạo transaction thu phí
				doPersistTransaction(refundFeeTransactions), 
				// Tạo entity RefundRequest
				doPersistTransactionRefundRequest(refundRequest)
		);
		// @formatter:on

		return refundRequest;
	}

	// --------------------------------------------------

	public TransactionRefundRequest confirmRefundTransaction(ConfirmRefundTransactionRequest confirmRequest)
			throws Exception {
		TransactionRefundRequest refundRequest = transactionRefundRequestService.findById(confirmRequest.getRequestId())
				.orElseThrow(() -> new RestException(CommonCode.NOT_FOUND, "Không tìm thấy refund request."));
		try {
			return confirmRefundTransaction(refundRequest);
		} catch (RestException e) {
			refundRequest.setReason(e.getMessage());
			transactionRefundRequestService.updateTransactionRefundRequestStatus(refundRequest.getId(),
					refundRequest.getMessage(), refundRequest.getReason(), new Date());
			throw e;
		}
	}

	public TransactionRefundRequest confirmRefundTransaction(TransactionRefundRequest refundRequest) throws Exception {
		Transaction childTransaction = null;

		switch (refundRequest.getStatus()) {
		case CREATED:
//			if (refundRequest.getType() == TransactionRefundType.REVERT) {
//				switch (TransactionStatus.valueOf(childTransaction.getStatus())) {
//				case APPROVED:
//				case REFUNDED:
//					break;
//				default:
//					throw new RestException(TransactionCode.TRANSACTION_STATUS_INVALID,
//							"Trạng thái hóa đơn không hợp lệ để hủy sang nhà cung cấp.");
//				}
//			}
			doUpdateTransactionRefundRequest(refundRequest, TransactionRefundStatus.CONFIRMED).execute();
		case CONFIRMED:
			if (refundRequest.getType() == TransactionRefundType.REVERT) {
				childTransaction = transactionService
						.findTransaction(refundRequest.getTransactionId(), TransactionType.PAYMENT, null)
						.orElseThrow(() -> new RestException(TransactionCode.TRANSACTION_NOT_FOUND,
								"Không tìm thấy hóa đơn."));
			}
			try {
				// @formatter:off
				transactionalExecutorService.transactionalExecute(
						doUpdateTransactionRefundRequest(refundRequest, TransactionRefundStatus.PENDING),
						refundRequest.getType() == TransactionRefundType.REVERT ? doCancelWithProvider(childTransaction) : Command.skip(),
						refundRequest.getType() == TransactionRefundType.REVERT ? doRefundTransaction(childTransaction) : Command.skip()
				);
				// @formatter:on
			} catch (FailedResultRestException e) {
				doUpdateTransactionRefundRequest(refundRequest, TransactionRefundStatus.FAILED).execute();
				throw new RestException(ProviderCode.PROVIDER_FAILED_RESULT, "Hủy sang nhà cung cấp thất bại.");
			}
		case PENDING:
			Payment payment = paymentService.findById(refundRequest.getTransactionId());
			// @formatter:off
			try {
				transactionalExecutorService.transactionalExecute(
						doUpdateTransactionRefundRequest(refundRequest, TransactionRefundStatus.WAITING_APPROVE),
						doRequestEmoney(refundRequest, payment)
				);
			} catch (FailedResultRestException e) {
				doUpdateTransactionRefundRequest(refundRequest, TransactionRefundStatus.REJECTING).execute();
				throw new RestException(ProviderCode.PROVIDER_FAILED_RESULT, e.getMessage());
			}
			// @formatter:on
			break;
		default:
			throw new RestException(CommonCode.REQUEST_INVALID, "Refund request status không hợp lệ.");
		}
		return refundRequest;
	}

	// --------------------------------------------------
	public TransactionRefundRequest executeRefundTransaction(ExecuteRefundTransactionRequest executeRequest)
			throws Exception {
		TransactionRefundRequest refundRequest = transactionRefundRequestService.findById(executeRequest.getRequestId())
				.orElseThrow(() -> new RestException(CommonCode.NOT_FOUND, "Không tìm thấy refund request."));

		try {
			return executeRefundTransaction(refundRequest, executeRequest);
		} catch (RestException e) {
			refundRequest.setReason(e.getMessage());
			refundRequest.setReason(e.getMessage());
			transactionRefundRequestService.updateTransactionRefundRequestStatus(refundRequest.getId(),
					refundRequest.getMessage(), refundRequest.getReason(), new Date());
			throw e;
		}
	}

	public TransactionRefundRequest executeRefundTransaction(TransactionRefundRequest refundRequest,
			ExecuteRefundTransactionRequest executeRequest) throws Exception {
		switch (executeRequest.getStatus()) {
		case "SUC":
			break;
		case "FAI":
		case "REJ":
			switch (refundRequest.getStatus()) {
			case PENDING:
			case WAITING_APPROVE:
				break;
			case REFUSE:
				return refundRequest;
			default:
				throw new RestException(CommonCode.REQUEST_INVALID,
						"Trạng thái Refund Request không hợp lệ để refuse.");
			}
			logger.info("Đang thực hiện refuse refund request với status emoney : {}", executeRequest.getStatus());
			refundRequest.setMessage(executeRequest.getMessage());
			refundRequest.setReason("Emoney trả về kết quả : " + executeRequest.getStatus() + ", reason : "
					+ executeRequest.getReason());

			// @formatter:off
			transactionalExecutorService.transactionalExecute(
					doRefuseRefundTransaction(refundRequest)
			);
			// @formatter:on

			return refundRequest;
		default:
			logger.info("ExecuteRefundTransactionRequest status invalid : {}", refundRequest.getStatus());
			throw new RestException(CommonCode.REQUEST_INVALID);
		}

		switch (refundRequest.getStatus()) {
		case APPROVED:
			return refundRequest;
		case PENDING:
		case WAITING_APPROVE:
			// Lấy giao dịch hoàn tiền và gd thu phí trong db
			List<Transaction> refundFeeTransactions = getRefundTransaction(refundRequest);

			if (refundFeeTransactions == null || refundFeeTransactions.isEmpty()) {
				throw new RestException(CommonCode.SYSTEM_ERROR, "Không thể lấy giao dịch thu và hoàn phí.");
			}

			// @formatter:off
			transactionalExecutorService.transactionalExecute(
					doUpdateTransactionRefundRequest(refundRequest, TransactionRefundStatus.APPROVED),
					doProcessMoney(refundFeeTransactions)
			);
			// @formatter:on
			break;
		default:
			throw new RestException(CommonCode.REQUEST_INVALID,
					"RefundRequest status không hợp lệ : " + refundRequest.getStatus());
		}
		return refundRequest;
	}
	// --------------------------------------------------

	public TransactionRefundRequest rejectRefundTransaction(ConfirmRefundTransactionRequest executeRequest)
			throws Exception {
		TransactionRefundRequest refundRequest = transactionRefundRequestService.findById(executeRequest.getRequestId())
				.orElseThrow(() -> new RestException(CommonCode.NOT_FOUND, "Không tìm thấy refund request."));
		return rejectRefundTransaction(refundRequest);
	}

	public TransactionRefundRequest rejectRefundTransaction(TransactionRefundRequest refundRequest) throws Exception {
		switch (refundRequest.getStatus()) {
		case CREATED:
		case REJECTING:
			transactionalExecutorService.transactionalExecute(doRejectRefundTransaction(refundRequest));
			return refundRequest;
		default:
			throw new RestException(CommonCode.REQUEST_INVALID,
					"Trạng thái hiện tại của refund request không cho phép reject.");
		}
	}

	// --------------------------------------------------
	/**
	 * Tính và tạo transaction refund (transient)
	 * 
	 * <p>
	 * Gồm giao dịch refund và refund_fee
	 * </p>
	 */
	private List<Transaction> getRefundTransaction(TransactionRefundRequest refundRequest,
			Transaction parentTransaction, Order order, long amount) {
		List<Transaction> result = new ArrayList<Transaction>();

		// Tính phí và tạo transaction
		TemplateSettingVO templateSettingVO = paymentServiceClient
				.getTemplateSettingByChannelAndMethod(parentTransaction.getMethod(), amount, order.getChannel());
		if (templateSettingVO == null) {
			throw new RestException(CommonCode.SYSTEM_ERROR, "Không thể lấy cấu hình phí.");
		}

		long userFee = getRefundFeeFromTemplateSettingForUser(templateSettingVO, amount);
		long merchantFee = getRefundFeeFromTemplateSettingForMerchant(templateSettingVO, amount);

		Long merchantId = transactionRefundRequestService.findMerchantIdByUsername(order.getChannel())
				.orElseThrow(() -> new RestException(CommonCode.SYSTEM_ERROR,
						"Không tìm thấy merchant id khi khởi tạo giao dịch thu phí hoàn tiền."));

		Transaction refundTransaction = new Transaction(new TransactionCreateRequest(order.getId(),
				parentTransaction.getBankCode(), parentTransaction.getChannel(), parentTransaction.getToUserId(),
				parentTransaction.getFromUserId(), amount, userFee, FeeType.RECEIVER.name(),
				TransferType.INSTANT.name(), TransactionStatus.PENDING, parentTransaction.getMethod(),
				TransactionType.REFUND.name(), parentTransaction.getId()));

		Transaction merchantFeeTransaction = new Transaction(
				new TransactionCreateRequest(order.getId(), parentTransaction.getBankCode(),
						parentTransaction.getChannel(), parentTransaction.getToUserId(), merchantId, merchantFee, 0l,
						FeeType.FREE.name(), TransferType.INSTANT.name(), TransactionStatus.PENDING,
						parentTransaction.getMethod(), TransactionType.REFUND_FEE.name(), parentTransaction.getId()));

		result.add(refundTransaction);
		result.add(merchantFeeTransaction);

		refundRequest.setUserFee(userFee);
		refundRequest.setMerchantFee(merchantFee);

		return result;
	}

	/**
	 * Tìm giao dịch refund liên quan đến refundRequest
	 * 
	 * <p>
	 * Gồm giao dịch refund và refund_fee
	 * </p>
	 */
	private List<Transaction> getRefundTransaction(TransactionRefundRequest refundRequest) {
		List<Transaction> refundFeeTransactions = transactionRefundRequestService
				.findRefundFeeTransactions(refundRequest.getId());
		if (refundFeeTransactions.isEmpty()) {
			throw new RestException(TransactionCode.TRANSACTION_NOT_FOUND, "Không tìm thấy refund fee transaction");
		}
		return refundFeeTransactions;
	}

	/**
	 * Tính phí hoàn cho user
	 */
	private Long getRefundFeeFromTemplateSettingForUser(TemplateSettingVO templateSettingVO, Long amount) {
		Long fee = 0L;
		if (templateSettingVO != null) {
			// tính phí theo công thức
			// @formatter:off
			double feeDouble = (templateSettingVO.getRefundFee() * amount / 100.0 - templateSettingVO.getRefundProcessingFee())
											* (templateSettingVO.getUserFeePercent() / 100.0);
			// @formatter:on
			// làm tròn lên
			fee = feeDouble >= 0 ? (long) Math.ceil(feeDouble) : (long) Math.floor(feeDouble);
		}
		return fee;
	}

	/**
	 * Tính phí hoàn cho merchant
	 */
	private Long getRefundFeeFromTemplateSettingForMerchant(TemplateSettingVO templateSettingVO, Long amount) {
		Long fee = 0L;

		if (templateSettingVO != null) {
			// tính phí theo công thức
			// @formatter:off
			double feeDouble = (templateSettingVO.getRefundFee() * amount / 100.0 - templateSettingVO.getRefundProcessingFee())
											* (1 - (templateSettingVO.getUserFeePercent() / 100.0));
			// @formatter:on
			// làm tròn lên
			fee = feeDouble >= 0 ? (long) Math.ceil(feeDouble) : (long) Math.floor(feeDouble);
		}

		return fee;
	}
	// --------------------------------------------------

	/**
	 * Lưu TransactionRefundRequest
	 */
	private Command doPersistTransactionRefundRequest(TransactionRefundRequest refundRequest) {
		return () -> {
			try {
				logger.info("Đang persist TransactionRefundRequest : {}", refundRequest);
				transactionRefundRequestService.save(refundRequest);
			} catch (DataIntegrityViolationException e) {
				logger.error(e.getMessage(), e);
				throw new RestException(CommonCode.REQUEST_INVALID, "Duplicate request.");
			} catch (Exception e) {
				logger.error(e.getMessage(), e);
				throw new RestException(CommonCode.SYSTEM_ERROR);
			}
		};
	}

	/**
	 * Lưu transaction
	 */
	private Command doPersistTransaction(List<Transaction> transactions) {
		return () -> {
			logger.info("Đang persist {} Transactions", transactions.size());
			for (Transaction transaction : transactions) {
				transactionService.save(transaction);
			}
		};
	}

	/**
	 * Thực hiện trừ tiền giao dịch
	 */
	private Command doProcessMoney(List<Transaction> transactions) {
		return () -> {
			logger.info("Đang processMoney {} Transactions", transactions.size());
			for (Transaction transaction : transactions) {
				walletService.processMoney(transaction);
				int rs = transactionService.updateTransactionStatus(transaction.getId(), TransactionStatus.APPROVED);
				if (rs != 1) {
					throw new RestException(CommonCode.SYSTEM_ERROR);
				}
			}
			logger.info("Đã processMoney {} Transactions", transactions.size());
		};
	}

	/**
	 * Cập nhật trạng thái TransactionRefundRequest
	 */
	private Command doUpdateTransactionRefundRequest(TransactionRefundRequest refundRequest,
			TransactionRefundStatus status) {
		return () -> {
			logger.info("Đang cập nhật trạng thái refund request sang {} : {}", status.name(), refundRequest);
			int rs = transactionRefundRequestService.updateTransactionRefundRequestStatus(refundRequest.getId(), status,
					refundRequest.getMessage(), refundRequest.getReason(), refundRequest.getReload(), new Date());
			if (rs != 1) {
				throw new RestException(CommonCode.SYSTEM_ERROR, "Lỗi khi cập nhật trạng thái Cancel Request");
			}
			refundRequest.setUpdatedTime(new Date());
			refundRequest.setStatus(status);
		};
	}

	/**
	 * Check có RefundRequest nào đang active không
	 * 
	 * @throws RestException : khi phát hiện có refund request available
	 */
	private Command doCheckActiveRefundRequest(String transactionId) {
		return () -> {
			logger.info("Đang check số active refund request với transaction id : {}", transactionId);
			int count = transactionRefundRequestService.getActiveRefundRequestCount(transactionId);
			if (count > 0) {
				throw new RestException(CommonCode.REQUEST_INVALID,
						"Không thể tạo thêm Refund Request khi chưa hoàn thành yêu cầu trước đó");
			}
		};
	}

	/**
	 * Check có tổng số tiền đã hoàn của gd có vượt giá trị gốc không
	 * 
	 * @param amount : parent transaction original amount
	 * 
	 * @throws RestException : khi phát hiện số tiền hoàn vượt quá
	 */
	private Command doCheckAmountRefundedRequest(TransactionRefundRequest refundRequest,
			Transaction parentTransaction) {
		return () -> {
			logger.info("Đang check amount refunded request với transaction id : {}", parentTransaction.getId());
			long refundedAmount = transactionRefundRequestService
					.getRefundAmountByTransactionAndStatus(parentTransaction.getId(), TransactionRefundStatus.APPROVED);

			if (refundedAmount > 0 && refundRequest.getType() == TransactionRefundType.REVERT) {
				throw new RestException(CommonCode.REQUEST_INVALID, "Không thể tạo thêm Refund Request type Revert.");
			}

			if (refundedAmount + refundRequest.getAmount() > parentTransaction.getAmount()) {
				throw new RestException(CommonCode.REQUEST_INVALID,
						"Không thể tạo thêm Refund Request với số tiền hoàn vượt quá "
								+ (parentTransaction.getAmount() - refundedAmount));
			}
		};
	}

	/**
	 * Hủy hóa đơn với nhà cung cấp
	 */
	private Command doRefundTransaction(Transaction childTransaction) throws Exception {
		return () -> {
			logger.info("Đang tiến hành refund transaction, txn id : {}", childTransaction.getId());

			if (TransactionStatus.valueOf(childTransaction.getStatus()) != TransactionStatus.APPROVED) {
				throw new RestException(TransactionCode.TRANSACTION_STATUS_INVALID,
						"Trạng thái hóa đơn không hợp lệ để hủy.");
			}

			walletService.processRefundMoney(childTransaction);

			int rs = transactionService.updateTransactionStatus(childTransaction.getId(), TransactionStatus.REFUNDED);
			if (rs != 1) {
				logger.error("Cập nhật trạng thái transaction -> REFUNDED thất bại, rs : {}", rs);
				throw new RestException(TransactionCode.TRANSACTION_UPDATE_STATUS_FAILED,
						"Cập nhật trạng thái giao dịch thất bại.");
			}

			childTransaction.setStatus(TransactionStatus.REFUNDED);
			childTransaction.setUpdateDate(new Date());
		};
	}

	/**
	 * Hủy hóa đơn với nhà cung cấp
	 */
	private Command doCancelWithProvider(Transaction childTransaction) throws Exception {
		return () -> {
			logger.info("Đang tiến hành hủy sang nhà cung cấp, txn id : {}", childTransaction.getId());

			switch (TransactionStatus.valueOf(childTransaction.getStatus())) {
			case APPROVED:
				break;
			case FAILED:
				logger.info("Skip cancel with provider for transaction status : {}", childTransaction.getStatus());
				return;
			default:
				throw new RestException(TransactionCode.TRANSACTION_STATUS_INVALID,
						"Trạng thái hóa đơn không hợp lệ để hủy sang nhà cung cấp.");
			}

			logger.info("Skip cancel with provider for transaction status : {}", childTransaction.getStatus());

			Rest<?> response = invoiceServiceClient.revertInvoice(childTransaction.getId());

			if (response == null) {
				throw new PendingResultRestException(WalletCode.INVOICE_SERVICE_CONNECTION_TIMEOUT,
						"Mất kết nối với hệ thống hủy hóa đơn, vui lòng thử lại sau.");
			}

			switch (response.getStatus()) {
			case "000":
			case "804": // INVOICE_REFUNDED
				break;
			case "003": // NOT_FOUND
			case "009": // FEATURE_NOT_AVAILABLE
			case "802": // INVOICE_NOT_FOUND
			case "803": // INVOICE_STATUS_INVALID
				throw new FailedResultRestException(WalletCode.INVOICE_SERVICE_FAILED_RESULT,
						"Hệ thống trả về mã lỗi thất bại (" + response.getStatus() + ") khi hủy hóa đơn.");
			case "414": // MERCHANT_CUSTOMER_NOT_FOUND
			case "603": // PROVIDER_FAILED_RESULT
			case "604": // PROVIDER_INVOICE_NOT_FOUND
			case "701": // CANCEL_FAILED_BY_TIME_INVALID
				throw new PendingResultRestException(WalletCode.INVOICE_SERVICE_FAILED_RESULT,
						"Nhà cung cấp trả về kết quả thất bại (" + response.getStatus() + ") khi hủy hóa đơn.");
			case "602": // PROVIDER_RESPONSE_ERROR
			case "606": // PROVIDER_PENDING_RESULT
				throw new PendingResultRestException(WalletCode.INVOICE_SERVICE_PENDING_RESULT,
						"Nhà cung cấp trả về kết quả pending (" + response.getStatus()
								+ ") khi hủy hóa đơn, hãy thử lại sau.");
			default:
				throw new PendingResultRestException(WalletCode.INVOICE_SERVICE_UNDEFINED_RESULT,
						"Hệ thống trả về mã lỗi chưa xác định (" + response.getStatus() + ") khi hủy hóa đơn.");
			}
		};
	}

	/**
	 * Request sang emoney
	 */
	private Command doRequestEmoney(TransactionRefundRequest refundRequest, Payment payment) {
		return () -> {
			RefundVAResponse response = emoneyServiceClient.requestReverseDeposit(payment.getRefId(),
					refundRequest.getId(), refundRequest.getAmount() + refundRequest.getUserFee(),
					refundRequest.getAccountId(), refundRequest.getNote());

			if (response == null) {
				throw new PendingResultRestException(ProviderCode.PROVIDER_CONNECT_TIMEOUT,
						"Emoney connection timeout");
			}

			refundRequest.setRefId(response.getRequestId());

			switch (response.getCode()) {
			case "SUC":
				switch (response.getReverseDeposit().getStatus()) {
				case "NEW":
					break;
				case "REJ":
					throw new FailedResultRestException(ProviderCode.PROVIDER_FAILED_RESULT,
							"Emoney trả về kết quả RevertDeposit status : " + response.getReverseDeposit().getStatus());
				default:
					throw new PendingResultRestException(ProviderCode.PROVIDER_PENDING_RESULT,
							"Emoney trả về kết quả RevertDeposit status : " + response.getReverseDeposit().getStatus());
				}
				return;
			case "FAI":
			case "INV":
				throw new FailedResultRestException(ProviderCode.PROVIDER_FAILED_RESULT,
						"Emoney trả về kết quả thất bại : " + response.getCode() + ", message : "
								+ response.getMessage() + ", reason : " + response.getReason());
			case "BUS":
			case "PEN":
				throw new PendingResultRestException(ProviderCode.PROVIDER_PENDING_RESULT,
						"Emoney trả về kết quả pending : " + response.getCode() + ", message : " + response.getMessage()
								+ ", reason : " + response.getReason());
			default:
				throw new PendingResultRestException(ProviderCode.PROVIDER_PENDING_RESULT,
						"Emoney trả về kết quả chưa xác định : " + response.getCode() + ", message : "
								+ response.getMessage() + ", reason : " + response.getReason());
			}

		};
	}

	/**
	 * Xóa giao dịch hoàn tiền thu phí và cập nhật refundRequest status thành reject
	 */
	private Command doRejectRefundTransaction(TransactionRefundRequest refundRequest) throws Exception {
		return () -> {
			logger.info("Đang tiến hành reject refund request : {}", refundRequest);
			List<Transaction> refundFeeTransactions = getRefundTransaction(refundRequest);
			if (refundFeeTransactions.isEmpty()) {
				throw new RestException(CommonCode.SYSTEM_ERROR, "Không tìm thấy Refund Fee Transactions");
			}

			refundRequest.setStatus(TransactionRefundStatus.REJECTED);
			refundRequest.setUpdatedTime(new Date());
			refundRequest.setRefundFeeTransactions(null);

			logger.info("Đang save refund request.");
			transactionRefundRequestService.save(refundRequest);
			logger.info("Đang delete {} transactions", refundFeeTransactions.size());
			transactionService.deleteTransactions(refundFeeTransactions);
		};
	}

	/**
	 * Chuyển status giao dịch hoàn tiền thu phí sang cancel và cập nhật
	 * refundRequest status thành refuse
	 */
	private Command doRefuseRefundTransaction(TransactionRefundRequest refundRequest) throws Exception {
		return () -> {
			logger.info("Đang tiến hành refuse refund request : {}", refundRequest);
			List<Transaction> refundFeeTransactions = getRefundTransaction(refundRequest);
			if (refundFeeTransactions.isEmpty()) {
				throw new RestException(CommonCode.SYSTEM_ERROR, "Không tìm thấy Refund Fee Transactions");
			}

			doUpdateTransactionRefundRequest(refundRequest, TransactionRefundStatus.REFUSE).execute();

			for (Transaction transaction : refundFeeTransactions) {
				int rs = transactionService.updateTransactionStatus(transaction.getId(), TransactionStatus.CANCELED);
				if (rs != 1) {
					throw new RestException(CommonCode.SYSTEM_ERROR, "Lỗi khi cập nhật trạng thái Transaction.");
				}
			}
		};
	}
	// --------------------------------------------------

}
