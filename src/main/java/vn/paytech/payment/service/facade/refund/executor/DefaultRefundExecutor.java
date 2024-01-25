package vn.paytech.payment.service.facade.refund.executor;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.IncorrectResultSizeDataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import vn.paytech.payment.client.InvoiceServiceClient;
import vn.paytech.payment.client.VcmsServiceClient;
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
import vn.paytech.payment.entity.Transaction;
import vn.paytech.payment.entity.TransactionRefundRequest;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.exception.result.FailedResultRestException;
import vn.paytech.payment.exception.result.PendingResultRestException;
import vn.paytech.payment.io.Rest;
import vn.paytech.payment.io.refund.RefundRequest;
import vn.paytech.payment.service.CommandExecutorService;
import vn.paytech.payment.service.OrderService;
import vn.paytech.payment.service.TransactionRefundRequestService;
import vn.paytech.payment.service.TransactionService;
import vn.paytech.payment.service.command.Command;
import vn.paytech.payment.service.command.NamedCommand;
import vn.paytech.payment.service.command.PaymentCommander;
import vn.paytech.payment.service.facade.fee.impl.CommonRefundFeeCalculator;
import vn.paytech.payment.service.facade.fee.io.CalculatePaymentFee;
import vn.paytech.payment.service.facade.refund.RefundExecutor;
import vn.paytech.payment.utils.AssertUtil;
import vn.paytech.payment.utils.CommonUtils;

/**
 * Facade phuc vu transaction
 */
@Service
public class DefaultRefundExecutor implements RefundExecutor {

	private static final Logger logger = LoggerFactory.getLogger(DefaultRefundExecutor.class);

	@Autowired
	protected TransactionService transactionService;

	@Autowired
	protected OrderService orderService;

	@Autowired
	protected TransactionRefundRequestService transactionRefundRequestService;

	@Autowired
	protected CommandExecutorService commandExecutorService;

	@Autowired
	protected CommonRefundFeeCalculator refundFeeCalculator;

	@Autowired
	protected VcmsServiceClient vcmsServiceClient;

	@Autowired
	protected InvoiceServiceClient invoiceServiceClient;

	@Autowired
	protected PaymentCommander paymentCommander;

	// --------------------- CORE ---------------------

	@Override
	public TransactionRefundRequest requestRefundTransaction(RefundRequest refundRequest) throws Exception {
		logger.info("[REFUND => REQUEST] Request Refund Transaction[{}]", refundRequest.getTransactionId());
		Transaction parentTransaction = transactionService.findById(refundRequest.getTransactionId());
		Order order = orderService.findById(parentTransaction.getRefId());
		long amount = calculateRefundAmount(refundRequest, parentTransaction, order);

		Date date = new Date();
		TransactionRefundRequest transactionRefundRequest = new TransactionRefundRequest();
		transactionRefundRequest.setId(CommonUtils.getNumericUUID());
		transactionRefundRequest.setRefId(refundRequest.getRequestId());
		transactionRefundRequest.setTransactionId(refundRequest.getTransactionId());
		transactionRefundRequest.setStatus(TransactionRefundStatus.CREATED);
		transactionRefundRequest.setOrderId(parentTransaction.getRefId());
		transactionRefundRequest.setMethod(parentTransaction.getMethod());
		transactionRefundRequest.setChannel(parentTransaction.getChannel());
		transactionRefundRequest.setAmount(amount);
		transactionRefundRequest.setType(refundRequest.getTransactionRefundType());
		transactionRefundRequest.setRefundType(refundRequest.getRefundType());
		transactionRefundRequest.setAccountId(refundRequest.getAccountNumber());
		transactionRefundRequest.setNote(refundRequest.getNote());
		transactionRefundRequest.setRequestUserId(refundRequest.getRequestUserId());
		transactionRefundRequest.setRequestUserName(refundRequest.getRequestUserName());
		transactionRefundRequest.setCreatedTime(date);
		transactionRefundRequest.setUpdatedTime(date);

		CalculatePaymentFee calculateRefundFee = calculateRefundFee(transactionRefundRequest, parentTransaction, order);
		transactionRefundRequest.setUserFee(calculateRefundFee.getUserFee());
		transactionRefundRequest.setMerchantFee(calculateRefundFee.getMerchantFee());

		List<Transaction> refundFeeTransactions = getRefundTransaction(transactionRefundRequest, calculateRefundFee,
				parentTransaction, order, transactionRefundRequest.getAmount());

		transactionRefundRequest.setRefundFeeTransactions(refundFeeTransactions);

		// @formatter:off
		commandExecutorService.transactionalExecute(
				doCheckActiveRefundRequest(transactionRefundRequest.getTransactionId()),
				doCheckAmountRefundedRequest(transactionRefundRequest, parentTransaction, amount),
				paymentCommander.doPersistTransaction(refundFeeTransactions), 
				doPersistTransactionRefundRequest(transactionRefundRequest)
		);
		// @formatter:on

		return transactionRefundRequest;
	}

	@Override
	public TransactionRefundRequest confirmRefundTransaction(TransactionRefundRequest refundRequest) throws Exception {
		logger.info("[REFUND => CONFIRM] Confirm TransactionRefundRequest[{}]", refundRequest.getId());
		switch (refundRequest.getStatus()) {
		case PENDING:
			logger.info("[PENDING] TransactionRefundRequest[{}]", refundRequest.getId());
			// @formatter:off - Hoàn với bank
			try {
				commandExecutorService.transactionalExecute(
						doUpdateTransactionRefundRequest(refundRequest, TransactionRefundStatus.WAITING_APPROVE),
						doRetrieveCancelResultWithBank(refundRequest)
				);
			} catch (FailedResultRestException e) {
				commandExecutorService.transactionalExecute(
						doUpdateTransactionRefundRequest(refundRequest, TransactionRefundStatus.REJECTING)
				);
				throw new RestException(ProviderCode.PROVIDER_FAILED_RESULT, e.getMessage());
			}
			break;
			// @formatter:on
		case CREATED:
			logger.info("[CREATED] TransactionRefundRequest[{}]", refundRequest.getId());
			// @formatter:off - Khởi tạo TransactionRefundRequest
			commandExecutorService.transactionalExecute(
					doUpdateTransactionRefundRequest(refundRequest, TransactionRefundStatus.CONFIRMED)
			);
			// @formatter:on
		case CONFIRMED:
			logger.info("[CONFIRMED] TransactionRefundRequest[{}]", refundRequest.getId());
			// @formatter:off - Hủy hóa đơn sang nhà cung cấp
			Transaction childTransaction = null;
			if (refundRequest.getType() == TransactionRefundType.REVERT) {
				childTransaction = transactionService
						.findTransaction(null, refundRequest.getTransactionId(), null, null, TransactionType.PAYMENT, null)
						.orElseThrow(() -> new RestException(TransactionCode.TRANSACTION_NOT_FOUND, "Không tìm thấy hóa đơn."));
			}
			try {
				commandExecutorService.transactionalExecute(
						doUpdateTransactionRefundRequest(refundRequest, TransactionRefundStatus.PENDING),
						refundRequest.getType() == TransactionRefundType.REVERT ? doCancelWithProvider(childTransaction) : Command.skip("Cancel with provider"),
						refundRequest.getType() == TransactionRefundType.REVERT ? paymentCommander.doUpdateTransactionStatus(childTransaction, TransactionStatus.REFUNDED) : Command.skip("Update child transaction status -> REFUNDED")
				);
			} catch (FailedResultRestException e) {
				logger.error(e.getMessage(), e);
				commandExecutorService.transactionalExecute(
						doUpdateTransactionRefundRequest(refundRequest, TransactionRefundStatus.FAILED)
				);
				throw new RestException(ProviderCode.PROVIDER_FAILED_RESULT, "Hủy sang nhà cung cấp thất bại, " + e.getMessage());
			}
			
			try {
				commandExecutorService.execute(
						doCancelWithBank(refundRequest)
				);
			} catch (FailedResultRestException e) {
				commandExecutorService.transactionalExecute(
						doUpdateTransactionRefundRequest(refundRequest, TransactionRefundStatus.REJECTING)
				);
				throw new RestException(ProviderCode.PROVIDER_FAILED_RESULT, "Hủy với napas thất bại, " + e.getMessage());
			}
			
			commandExecutorService.transactionalExecute(
					doUpdateTransactionRefundRequest(refundRequest, TransactionRefundStatus.WAITING_APPROVE)
			);
			break;
			// @formatter:on
		default:
			throw new RestException(CommonCode.REQUEST_INVALID,
					"RefundRequest status không hợp lệ : " + refundRequest.getStatus());
		}
		return refundRequest;
	}

	@Override
	public TransactionRefundRequest approveRefundTransaction(TransactionRefundRequest refundRequest) throws Exception {
		logger.info("[REFUND => APPROVE] TransactionRefundRequest[{}]", refundRequest.getId());
		switch (refundRequest.getStatus()) {
		case APPROVED:
			return refundRequest;
		case WAITING_APPROVE:
			logger.info("[WAITING_APPROVE] TransactionRefundRequest[{}]", refundRequest.getId());
			// @formatter:off - Xử lý giao dịch hoàn
			List<Transaction> refundFeeTransactions = getRefundTransaction(refundRequest);
			AssertUtil.notEmpty(
					refundFeeTransactions, 
					CommonCode.SYSTEM_ERROR,
					"Không thể lấy giao dịch thu và hoàn phí."
			);
			commandExecutorService.transactionalExecute(
					doUpdateTransactionRefundRequest(refundRequest, TransactionRefundStatus.APPROVED),
					paymentCommander.doProcessMoney(refundFeeTransactions)
			);
			// Post Approve
			postApproveTransactionRefundRequest(refundRequest);
			// @formatter:on
			break;
		default:
			throw new RestException(CommonCode.REQUEST_INVALID,
					"RefundRequest status không hợp lệ : " + refundRequest.getStatus());
		}
		return refundRequest;
	}

	@Override
	public TransactionRefundRequest executeRefundTransaction(TransactionRefundRequest refundRequest) throws Exception {
		logger.info("[REFUND => EXECUTE] TransactionRefundRequest[{}]", refundRequest.getId());
		switch (refundRequest.getStatus()) {
		case CREATED:
		case CONFIRMED:
		case PENDING:
			confirmRefundTransaction(refundRequest);
		case WAITING_APPROVE:
		case APPROVED:
			return approveRefundTransaction(refundRequest);
		default:
			return refundRequest;
		}
	}

	@Override
	public TransactionRefundRequest rejectRefundTransaction(TransactionRefundRequest refundRequest) throws Exception {
		logger.info("[REFUND => REJECT] TransactionRefundRequest[{}]", refundRequest.getId());
		switch (refundRequest.getStatus()) {
		case CREATED:
		case REJECTING:
			commandExecutorService.transactionalExecute(doRejectRefundTransaction(refundRequest));
			return refundRequest;
		default:
			throw new RestException(CommonCode.REQUEST_INVALID,
					"Trạng thái hiện tại của refund request không cho phép reject.");
		}
	}

	@Override
	public TransactionRefundRequest retrieveRefundTransaction(TransactionRefundRequest refundRequest) throws Exception {
		logger.info("[REFUND => RETRIEVE] TransactionRefundRequest[{}]", refundRequest.getId());
		try {
			executeRefundTransaction(refundRequest);
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
		}
		return refundRequest;
	}

	// --------------------- CONFIG ---------------------

	/**
	 * Cho phép hủy Payment với nhiều hóa đơn không.
	 */
	protected boolean isEnableRefundMultiBill() {
		return false;
	}

	/**
	 * Cho phép merchant free refund fee
	 */
	protected boolean isEnableFreeMerchantRefundFee(Transaction parentTransaction) {
		return false;
	}

	// --------------------- FUNCTION ---------------------

	protected void validateRequestRefundTransaction(RefundRequest refundRequest, Transaction parentTransaction) {
		// @formatter:off
		AssertUtil.isTrue(
				TransactionStatus.valueOf(parentTransaction.getStatus()) == TransactionStatus.APPROVED, 
				CommonCode.REQUEST_INVALID,
				"Trạng thái của giao dịch không hợp lệ."
		);
		AssertUtil.isTrue(
				!StringUtils.hasText(parentTransaction.getParentId()), 
				CommonCode.REQUEST_INVALID,
				"Giao dịch không phải là giao dịch thu tiền."
		);
		if (!isEnableRefundMultiBill() && refundRequest.getTransactionRefundType() == TransactionRefundType.REVERT) {
			logger.info("Đang kiểm tra bill có duy nhất 1 hóa đơn không.");
			try {
				transactionService.findTransaction(null, parentTransaction.getId(), null, null, TransactionType.PAYMENT, null)
						.orElseThrow(() -> new RestException(TransactionCode.TRANSACTION_NOT_FOUND, "Không tìm thấy child transaction"));
			} catch (IncorrectResultSizeDataAccessException e) {
				logger.info(e.getMessage(), e);
				throw new RestException(CommonCode.REQUEST_INVALID, "Không hỗ trợ hủy hóa đơn nhiều kỳ.");
			} catch (Exception e) {
				throw e;
			}
		}
		// @formatter:on
	}

	protected long calculateRefundAmount(RefundRequest refundRequest, Transaction parentTransaction, Order order) {
		long refundableAmount = Math.max(
				parentTransaction.getAmount() - Optional.ofNullable(parentTransaction.getDiscount()).orElse(0l), 0);
		long amount = Optional.ofNullable(refundRequest.getAmount()).orElse(refundableAmount).longValue();
		AssertUtil.isTrue(refundableAmount > 0, CommonCode.REQUEST_INVALID,
				"Số tiền không hợp lệ, giao dịch không đủ điều kiện refund.");
		AssertUtil.isTrue(amount > 0 && amount <= refundableAmount, CommonCode.REQUEST_INVALID,
				"Số tiền không hợp lệ.");
		return amount;
	}

	protected CalculatePaymentFee calculateRefundFee(TransactionRefundRequest refundRequest,
			Transaction parentTransaction, Order order) {
		logger.info("Đang tính phí hoàn.");
		CalculatePaymentFee calculateRefundFee = refundFeeCalculator.calculatePaymentFee(refundRequest.getAmount(), 0l,
				refundRequest.getMethod(), refundRequest.getChannel());
		if (isEnableFreeMerchantRefundFee(parentTransaction)) {
			calculateRefundFee.setMerchantFee(0l);
		}
		return calculateRefundFee;
	}

	/**
	 * Tính và khởi tạo transaction refund (transient)
	 * 
	 * <p>
	 * Gồm giao dịch refund và refund_fee
	 * </p>
	 */
	protected List<Transaction> getRefundTransaction(TransactionRefundRequest refundRequest,
			CalculatePaymentFee calculateRefundFee, Transaction parentTransaction, Order order, long amount) {
		logger.info("Đang tạo gd hoàn & phí hoàn.");
		List<Transaction> result = new ArrayList<Transaction>();
		Date date = new Date();
		if (calculateRefundFee.getMerchantFee() > 0) {
			Long merchantId = transactionRefundRequestService.findMerchantIdByUsername(order.getChannel())
					.orElseThrow(() -> new RestException(CommonCode.SYSTEM_ERROR,
							"Không tìm thấy merchant id khi khởi tạo giao dịch thu phí hoàn tiền."));
			Transaction merchantFeeTransaction = new Transaction();
			merchantFeeTransaction.setStatus(TransactionStatus.PENDING);
			merchantFeeTransaction.setParentId(parentTransaction.getId());
			merchantFeeTransaction.setFromUserId(parentTransaction.getToUserId());
			merchantFeeTransaction.setToUserId(merchantId);
			merchantFeeTransaction.setAmount(calculateRefundFee.getMerchantFee());
			merchantFeeTransaction.setFee(0l);
			merchantFeeTransaction.setDiscount(0l);
			merchantFeeTransaction.setType(TransactionType.REFUND_FEE.name());
			merchantFeeTransaction.setMethod(parentTransaction.getMethod());
			merchantFeeTransaction.setBankCode(parentTransaction.getBankCode());
			merchantFeeTransaction.setTransferType(TransferType.INSTANT.name());
			merchantFeeTransaction.setChannel(parentTransaction.getChannel());
			merchantFeeTransaction.setRefId(order.getId());
			merchantFeeTransaction.setCreateDate(date);
			merchantFeeTransaction.setUpdateDate(date);
			merchantFeeTransaction.setVerifyCount(0);
			merchantFeeTransaction.setFee(0l);
			merchantFeeTransaction.setFeeType(FeeType.FREE.name());
			result.add(merchantFeeTransaction);
		}

		Transaction refundTransaction = new Transaction();
		refundTransaction.setStatus(TransactionStatus.PENDING);
		refundTransaction.setParentId(parentTransaction.getId());
		refundTransaction.setFromUserId(parentTransaction.getToUserId());
		refundTransaction.setToUserId(parentTransaction.getFromUserId());
		refundTransaction.setAmount(amount + calculateRefundFee.getUserFee());
		refundTransaction.setFee(0l);
		refundTransaction.setDiscount(0l);
		refundTransaction.setType(TransactionType.REFUND.name());
		refundTransaction.setMethod(parentTransaction.getMethod());
		refundTransaction.setBankCode(parentTransaction.getBankCode());
		refundTransaction.setTransferType(TransferType.INSTANT.name());
		refundTransaction.setChannel(parentTransaction.getChannel());
		refundTransaction.setRefId(order.getId());
		refundTransaction.setCreateDate(date);
		refundTransaction.setUpdateDate(date);
		refundTransaction.setVerifyCount(0);
		refundTransaction.setFee(0l);
		refundTransaction.setFeeType(FeeType.FREE.name());
		result.add(refundTransaction);
		return result;
	}

	/**
	 * Tìm giao dịch refund liên quan đến refundRequest
	 * 
	 * <p>
	 * Gồm giao dịch refund và refund_fee
	 * </p>
	 */
	protected List<Transaction> getRefundTransaction(TransactionRefundRequest refundRequest) {
		List<Transaction> refundFeeTransactions = transactionRefundRequestService
				.findRefundFeeTransactions(refundRequest.getId());
		if (refundFeeTransactions.isEmpty()) {
			throw new RestException(TransactionCode.TRANSACTION_NOT_FOUND, "Không tìm thấy refund fee transaction");
		}
		return refundFeeTransactions;
	}

	/**
	 * Xử lý sau khi approve TransactionRefundRequest
	 */
	protected void postApproveTransactionRefundRequest(TransactionRefundRequest refundRequest) {
		// @formatter:off
		commandExecutorService.asyncExecute(
				doNotifyPostApproveTransactionRefundRequest(refundRequest)
		);
		// @formatter:on
	}

	// --------------------- COMMAND ---------------------

	/**
	 * Lưu TransactionRefundRequest
	 */
	protected NamedCommand<Void> doPersistTransactionRefundRequest(TransactionRefundRequest refundRequest) {
		return Command.withName("Persist TransactionRefundRequest[" + refundRequest.getId() + "]").command(() -> {
			try {
				transactionRefundRequestService.save(refundRequest);
				return null;
			} catch (DataIntegrityViolationException e) {
				logger.error(e.getMessage(), e);
				throw new RestException(CommonCode.REQUEST_INVALID, "Duplicate request.");
			} catch (Exception e) {
				logger.error(e.getMessage(), e);
				throw new RestException(CommonCode.SYSTEM_ERROR);
			}
		});
	}

	/**
	 * Cập nhật trạng thái TransactionRefundRequest
	 */
	protected NamedCommand<Void> doUpdateTransactionRefundRequest(TransactionRefundRequest refundRequest,
			TransactionRefundStatus status) {
		// @formatter:off
		return Command.withName("Update TransactionRefundRequest[" + refundRequest.getId() + "] status -> " + status.name()).command(() -> {
			refundRequest.setUpdatedTime(new Date());
			if(transactionRefundRequestService.updateTransactionRefundRequestStatus(refundRequest.getId(), status, refundRequest.getMessage(), refundRequest.getReason(), refundRequest.getReload(), refundRequest.getUpdatedTime()) != 1) {
				logger.error("Update TransactionRefundRequest status failed. Id : {}, Current Status : {}, Incoming Status : {}", refundRequest.getId(), refundRequest.getStatus().name(), status.name());
				throw new RestException(CommonCode.SYSTEM_ERROR, "Lỗi khi cập nhật trạng thái TransactionRefundRequest");
			}
			refundRequest.setStatus(status);
			return null;
		});
		// @formatter:on
	}

	/**
	 * Check có RefundRequest nào đang active không
	 * 
	 * @throws RestException : khi phát hiện có refund request available
	 */
	protected NamedCommand<Void> doCheckActiveRefundRequest(String transactionId) {
		return Command.withName("Check số active refund request với transaction id : " + transactionId).command(() -> {
			// @formatter:off
			AssertUtil.isTrue(
					transactionRefundRequestService.getActiveRefundRequestCount(transactionId) == 0, 
					CommonCode.REQUEST_INVALID,
					"Không thể tạo thêm Refund Request khi chưa hoàn thành yêu cầu trước đó."
			);
			return null;
			// @formatter:on
		});
	}

	/**
	 * Check có tổng số tiền đã hoàn của gd có vượt giá trị gốc không
	 * 
	 * @param amount : parent transaction original amount
	 * 
	 * @throws RestException : khi phát hiện số tiền hoàn vượt quá
	 */
	protected NamedCommand<Void> doCheckAmountRefundedRequest(TransactionRefundRequest refundRequest,
			Transaction parentTransaction, long refundableAmount) {
		// @formatter:off
		return Command.withName("Check amount refunded request với transaction id : " + parentTransaction.getId()).command(() -> {
			long refundedAmount = transactionRefundRequestService.getRefundAmountByTransactionAndStatus(parentTransaction.getId(), TransactionRefundStatus.APPROVED);
			AssertUtil.isTrue(
					refundedAmount + refundRequest.getAmount() <= refundableAmount, 
					CommonCode.REQUEST_INVALID,
					"Không thể tạo thêm Refund Request với số tiền hoàn vượt quá " + (parentTransaction.getAmount() - refundedAmount)
			);
			return null;
		});
		// @formatter:on
	}

	/**
	 * Hủy hóa đơn với nhà cung cấp
	 */
	protected NamedCommand<Void> doCancelWithProvider(Transaction childTransaction) throws Exception {
		return Command.withName("Hủy sang nhà cung cấp Transaction[" + childTransaction.getId() + "]").command(() -> {
			switch (TransactionStatus.valueOf(childTransaction.getStatus())) {
			case APPROVED:
				break;
			case FAILED:
				logger.info("Skip cancel with provider for transaction status : {}", childTransaction.getStatus());
				return null;
			default:
				throw new RestException(TransactionCode.TRANSACTION_STATUS_INVALID,
						"Trạng thái hóa đơn không hợp lệ để hủy sang nhà cung cấp.");
			}

			Rest<?> response = invoiceServiceClient.revertInvoice(childTransaction.getId());

			if (response == null) {
				throw new PendingResultRestException(WalletCode.INVOICE_SERVICE_CONNECTION_TIMEOUT,
						"Mất kết nối với hệ thống hủy hóa đơn, vui lòng thử lại sau.");
			}

			switch (response.getStatus()) {
			case "000":
			case "804": // INVOICE_REFUNDED
				return null;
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
		});
	}

	/**
	 * Hoàn hủy giao dịch với bank
	 */
	protected NamedCommand<Void> doCancelWithBank(TransactionRefundRequest refundRequest) {
		return Command.skip("Cancel With Bank.");
	}

	/**
	 * Hoàn hủy giao dịch với bank
	 */
	protected NamedCommand<Void> doRetrieveCancelResultWithBank(TransactionRefundRequest refundRequest) {
		return Command.skip("Retrieve Refund Transaction With Bank.");
	}

	/**
	 * Xóa giao dịch hoàn tiền thu phí và cập nhật refundRequest status thành reject
	 */
	protected NamedCommand<Void> doRejectRefundTransaction(TransactionRefundRequest refundRequest) throws Exception {
		return Command.withName("Reject TransactionRefundRequest[" + refundRequest.getId() + "]").command(() -> {
			List<Transaction> refundFeeTransactions = getRefundTransaction(refundRequest);

			// @formatter:off
			AssertUtil.notEmpty(
					refundFeeTransactions, 
					CommonCode.SYSTEM_ERROR, 
					"Không tìm thấy Refund Fee Transactions"
			);
			// @formatter:on

			refundRequest.setStatus(TransactionRefundStatus.REJECTED);
			refundRequest.setUpdatedTime(new Date());
			refundRequest.setRefundFeeTransactions(null);

			logger.info("Đang update TransactionRefundRequest[{}].", refundRequest.getId());
			transactionRefundRequestService.save(refundRequest);
			logger.info("Đang delete {} transactions", refundFeeTransactions.size());
			transactionService.deleteTransactions(refundFeeTransactions);
			return null;
		});
	}

	/**
	 * Chuyển status giao dịch hoàn tiền thu phí sang cancel và cập nhật
	 * refundRequest status thành refuse
	 */
	protected NamedCommand<Void> doRefuseRefundTransaction(TransactionRefundRequest refundRequest) throws Exception {
		return Command.withName("Refuse TransactionRefundRequest[" + refundRequest.getId() + "]").command(() -> {
			List<Transaction> refundFeeTransactions = getRefundTransaction(refundRequest);
			// @formatter:off
			AssertUtil.notEmpty(
					refundFeeTransactions, 
					CommonCode.SYSTEM_ERROR, 
					"Không tìm thấy Refund Fee Transactions"
			);
			// @formatter:on
			doUpdateTransactionRefundRequest(refundRequest, TransactionRefundStatus.REFUSE).get();
			for (Transaction transaction : refundFeeTransactions) {
				paymentCommander.doUpdateTransactionStatus(transaction, TransactionStatus.CANCELED).get();
			}
			return null;
		});
	}

	/**
	 * Refund Record Request sang vcms
	 */
	protected NamedCommand<Void> doNotifyPostApproveTransactionRefundRequest(TransactionRefundRequest refundRequest) {
		// @formatter:off
		return Command.withName("Notify Vcms Post Approve TransactionRefundRequest.").command(() -> {
			vcmsServiceClient.refundRecord(refundRequest.getId(), refundRequest.getTransactionId(), refundRequest.getAmount() + refundRequest.getUserFee());
			return null;
		});
		// @formatter:on
	}
}
