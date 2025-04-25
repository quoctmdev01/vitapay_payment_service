package vn.paytech.payment.service.facade.refund.executor;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.ObjectMapper;

import brave.Tracer;
import vn.paytech.payment.client.InvoiceServiceClient;
import vn.paytech.payment.client.VcmsServiceClient;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JCode.ProviderCode;
import vn.paytech.payment.common.JCode.TransactionCode;
import vn.paytech.payment.common.JCode.WalletCode;
import vn.paytech.payment.common.JConstants.FeeType;
import vn.paytech.payment.common.JConstants.Method;
import vn.paytech.payment.common.JConstants.OutboxEventStatus;
import vn.paytech.payment.common.JConstants.TransactionRefundOperation;
import vn.paytech.payment.common.JConstants.TransactionRefundScope;
import vn.paytech.payment.common.JConstants.TransactionRefundStatus;
import vn.paytech.payment.common.JConstants.TransactionRefundType;
import vn.paytech.payment.common.JConstants.TransactionStatus;
import vn.paytech.payment.common.JConstants.TransactionType;
import vn.paytech.payment.common.JConstants.TransferType;
import vn.paytech.payment.entity.Order;
import vn.paytech.payment.entity.RetrieveRefundOutboxEvent;
import vn.paytech.payment.entity.Transaction;
import vn.paytech.payment.entity.TransactionRefundRequest;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.exception.result.FailureResultRestException;
import vn.paytech.payment.exception.result.PendingResultRestException;
import vn.paytech.payment.io.Rest;
import vn.paytech.payment.outbox.refund.RetrieveRefundOutboxData;
import vn.paytech.payment.service.OrderService;
import vn.paytech.payment.service.RetrieveRefundOutboxEventService;
import vn.paytech.payment.service.TransactionRefundRequestService;
import vn.paytech.payment.service.TransactionService;
import vn.paytech.payment.service.command.Commands;
import vn.paytech.payment.service.command.NamedCommand;
import vn.paytech.payment.service.command.executor.service.CommandExecutorService;
import vn.paytech.payment.service.commander.PaymentCommander;
import vn.paytech.payment.service.facade.fee.impl.CommonRefundFeeCalculator;
import vn.paytech.payment.service.facade.fee.io.CalculateFeeData;
import vn.paytech.payment.service.facade.refund.RefundExecutor;
import vn.paytech.payment.service.facade.refund.validator.ProductRefundConfigFactory;
import vn.paytech.payment.service.facade.refund.valueobj.RefundRequest;
import vn.paytech.payment.service.facade.refund.valueobj.TransactionAggregateData;
import vn.paytech.payment.service.facade.refund.valueobj.TransactionAggregateProjection;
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
	protected CommonRefundFeeCalculator refundFeeCalculator;

	@Autowired
	protected VcmsServiceClient vcmsServiceClient;

	@Autowired
	protected InvoiceServiceClient invoiceServiceClient;

	@Autowired
	protected RetrieveRefundOutboxEventService retrieveRefundOutboxEventService;

	@Autowired
	protected PaymentCommander paymentCommander;

	@Autowired
	protected CommandExecutorService commandExecutorService;

	@Autowired
	protected ProductRefundConfigFactory productRefundConfigFactory;

	@Autowired
	protected Tracer tracer;

	@Autowired
	protected ObjectMapper mapper;

	// --------------------- CORE ---------------------

	@Override
	public TransactionRefundRequest requestRefundTransaction(RefundRequest refundRequest) throws Exception {
		logger.info("[REFUND => REQUEST] Request Refund Transaction[{}]", refundRequest.getTransactionId());
		// @formatter:off - Define
		Transaction parentTransaction = null;
		Order order = null;
		TransactionAggregateData transactionAggregateData = null;
		CalculateFeeData calculateRefundFee = null;
		List<Transaction> refundFeeTransactions = null;
		// @formatter:on

		// @formatter:off - Init
		parentTransaction = transactionService.findById(refundRequest.getTransactionId());
		order = orderService.findById(parentTransaction.getRefId());
		long amount = calculateRefundAmount(refundRequest, parentTransaction, order);

		Date date = new Date();
		TransactionRefundRequest transactionRefundRequest = new TransactionRefundRequest();
		transactionRefundRequest.setId(CommonUtils.getNumericUUID());
		transactionRefundRequest.setRefId(refundRequest.getRequestId());
		transactionRefundRequest.setTransactionId(refundRequest.getTransactionId());
		transactionRefundRequest.setStatus(TransactionRefundStatus.CREATED);
		transactionRefundRequest.setOrderId(parentTransaction.getRefId());
		transactionRefundRequest.setMethod(parentTransaction.getMethod());
		transactionRefundRequest.setBankCode(parentTransaction.getBankCode());
		transactionRefundRequest.setChannel(parentTransaction.getChannel().trim());
		transactionRefundRequest.setAmount(amount);
		transactionRefundRequest.setAccountId(refundRequest.getAccountNumber());
		transactionRefundRequest.setNote(refundRequest.getNote());
		transactionRefundRequest.setRequestUserId(refundRequest.getRequestUserId());
		transactionRefundRequest.setRequestUserName(refundRequest.getRequestUserName());
		transactionRefundRequest.setCreatedTime(date);
		transactionRefundRequest.setUpdatedTime(date);
		
		// Calculate Fee & Validate
		transactionAggregateData = getTransactionAggregateData(transactionRefundRequest, order, parentTransaction);
		validate(transactionAggregateData);
		
		transactionRefundRequest.setScope(refundRequest.getRefundScope());
		transactionRefundRequest.setType(getRefundType(transactionAggregateData));
		
		calculateRefundFee = calculateRefundFee(transactionAggregateData);
		transactionRefundRequest.setUserFee(calculateRefundFee.getUserFee());
		transactionRefundRequest.setMerchantFee(calculateRefundFee.getMerchantFee());
		
		transactionRefundRequest.setOperation(getRefundOperation(transactionAggregateData));

		refundFeeTransactions = getRefundTransaction(transactionAggregateData, calculateRefundFee);
		transactionRefundRequest.setRefundFeeTransactions(refundFeeTransactions);
		// @formatter:on

		// @formatter:off - Persist
		commandExecutorService.transactional().execute(
				doCheckActiveRefundRequest(transactionRefundRequest.getTransactionId()),
				doCheckAmountRefundedRequest(transactionRefundRequest, parentTransaction),
				paymentCommander.doPersist(refundFeeTransactions), 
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
				commandExecutorService.transactional().execute(
						doUpdateTransactionRefundRequest(refundRequest, TransactionRefundStatus.WAITING_APPROVE),
						doRetrieveCancelResultWithBank(refundRequest)
				);
			} catch (FailureResultRestException e) {
				commandExecutorService.transactional().execute(
						doUpdateTransactionRefundRequest(refundRequest, TransactionRefundStatus.REJECTING)
				);
				throw new RestException(ProviderCode.PROVIDER_FAILED_RESULT, e.getMessage());
			}
			break;
			// @formatter:on
		case CREATED:
			logger.info("[CREATED] TransactionRefundRequest[{}]", refundRequest.getId());
			// @formatter:off - Khởi tạo TransactionRefundRequest
			commandExecutorService.transactional().execute(
					doUpdateTransactionRefundRequest(refundRequest, TransactionRefundStatus.CONFIRMED)
			);
			// @formatter:on
		case CONFIRMED:
			logger.info("[CONFIRMED] TransactionRefundRequest[{}]", refundRequest.getId());
			// @formatter:off - Hủy hóa đơn sang nhà cung cấp
			refundRequest.setRefundRequestId(generateRefundRequestId(refundRequest));
			RetrieveRefundOutboxEvent outboxEvent = createOutboxEvent(refundRequest);
			commandExecutorService.transactional().execute(
					doUpdateTransactionRefundRequest(refundRequest, TransactionRefundStatus.PENDING),
					doPersistOutboxEvent(outboxEvent),
					doPersistTransactionRefundRequest(refundRequest)
			);
			
			setUpRetry(refundRequest);
			
			try {
				commandExecutorService.execute(
						doCancelWithBank(refundRequest)
				);
			} catch (FailureResultRestException e) {
				commandExecutorService.transactional().execute(
						doUpdateTransactionRefundRequest(refundRequest, TransactionRefundStatus.REJECTING)
				);
				throw new RestException(ProviderCode.PROVIDER_FAILED_RESULT, "Hủy qua Bank thất bại, " + e.getMessage());
			}
			
			commandExecutorService.transactional().asynchronous().execute(
					doDeleteOutboxEvent(outboxEvent)
			);
			
			commandExecutorService.transactional().execute(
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

	protected void setUpRetry(TransactionRefundRequest refundRequest) {
		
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
			commandExecutorService.transactional().execute(
					doUpdateTransactionRefundRequest(refundRequest, TransactionRefundStatus.APPROVED),
					doRefundBills(refundRequest),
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
			commandExecutorService.transactional()
					.execute(doRejectRefundTransaction(refundRequest, TransactionRefundStatus.REJECTED));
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

	// --------------------- FUNCTION ---------------------

	/**
	 * Lấy Amount và {@link TransactionRefundScope}
	 */
	protected long calculateRefundAmount(RefundRequest refundRequest, Transaction parentTransaction, Order order) {
		// @formatter:off
		long refundableAmount = Math.max(parentTransaction.getAmount() - Optional.ofNullable(parentTransaction.getDiscount()).orElse(0l), 0);
		long amount = Optional.ofNullable(refundRequest.getAmount()).orElse(refundableAmount).longValue();
		AssertUtil.isTrue(
				refundableAmount > 0, 
				CommonCode.REQUEST_INVALID,
				"Giao dịch không đủ điều kiện refund."
		);
		AssertUtil.isTrue(
				amount > 0 && amount <= refundableAmount, 
				CommonCode.REQUEST_INVALID,
				"Số tiền không hợp lệ"
		);
		refundRequest.setRefundScope(amount == refundableAmount ? TransactionRefundScope.ALL : TransactionRefundScope.PARTIAL);
		// @formatter:on
		return amount;
	}

	/**
	 * Lấy dữ liệu tổng hợp
	 */
	protected TransactionAggregateData getTransactionAggregateData(TransactionRefundRequest refundRequest, Order order,
			Transaction parentTransaction) {
		List<TransactionAggregateProjection> transactionAggregateProjections = transactionService
				.findTransactionAggregateProjection(parentTransaction.getRefId(), parentTransaction.getId(),
						TransactionType.PAYMENT, null, parentTransaction.getChannel());
		Map<String, Long> datas = new HashMap<>();
		int count = 0;
		for (TransactionAggregateProjection projection : transactionAggregateProjections) {
			datas.put(projection.getStatus(), projection.getCount());
			count += projection.getCount();
		}
		return new TransactionAggregateData(refundRequest, order, parentTransaction, datas, count);
	}

	/**
	 * Validate
	 */
	protected void validate(TransactionAggregateData transactionAggregateData) {
		productRefundConfigFactory.getRefundValidatorConfig(transactionAggregateData.getOrder().getProviderCode())
				.validate(transactionAggregateData);
	}

	/**
	 * Tính phí hoàn
	 */
	protected CalculateFeeData calculateRefundFee(TransactionAggregateData transactionAggregateData) {
		// @formatter:off
		if (transactionAggregateData.getTransactionRefundRequest().getType() == TransactionRefundType.REFUND_ONLY) {
			long merchantFee = transactionService
					.findTransaction(null, transactionAggregateData.getParentTransaction().getId(), null, null, TransactionType.FEE, null)
					.flatMap(t -> Optional.of(t.getAmount()))
					.orElse(0l);
			return CalculateFeeData.builder()
					.userFee(transactionAggregateData.getParentTransaction().getFee())
					.merchantFee(merchantFee)
					.build();
		}
		return refundFeeCalculator.calculateFee(
				transactionAggregateData.getTransactionRefundRequest().getAmount(), 
				0l,
				Method.valueOf(transactionAggregateData.getTransactionRefundRequest().getMethod()),
				transactionAggregateData.getTransactionRefundRequest().getChannel()
		);
		// @formatter:on
	}

	protected TransactionRefundType getRefundType(TransactionAggregateData transactionAggregateData) {
		// @formatter:off
		switch (transactionAggregateData.getTransactionRefundRequest().getScope()) {
		case ALL:
			AssertUtil.isTrue(
					transactionAggregateData.getDatas().size() == 1, 
					CommonCode.REQUEST_INVALID,
					"Yêu cầu hoàn toàn phần thất bại khi có nhiều trạng thái hóa đơn."
			);
			switch (transactionAggregateData.getDatas().keySet().stream().findFirst().orElse("")) {
			case "APPROVED":
				return TransactionRefundType.REVERT;
			case "FAILED":
				return TransactionRefundType.REFUND_ONLY;
			default:
				throw new RestException(CommonCode.REQUEST_INVALID, "Trạng thái hóa đơn không hợp lệ.");
			}
		case PARTIAL:
			AssertUtil.isTrue(
					transactionAggregateData.getDatas().size() != 1 || !transactionAggregateData.getDatas().keySet().stream().findFirst().get().equals(TransactionStatus.FAILED.name()), 
					CommonCode.REQUEST_INVALID,
					"Yêu cầu hoàn một phần thất bại khi tất cả hóa đơn có là trạng thái thất bại."
			);
			return transactionAggregateData.getDatas().getOrDefault(TransactionStatus.FAILED.name(), 0l) == 0 ? TransactionRefundType.PARTIAL_REVERT : TransactionRefundType.REFUND_ONLY;
		default:
			throw new RestException(CommonCode.REQUEST_INVALID);
		}
		// @formatter:on
	}

	protected TransactionRefundOperation getRefundOperation(TransactionAggregateData transactionAggregateData) {
		return TransactionRefundOperation.REFUND;
	}

	/**
	 * Tính và khởi tạo transaction refund (transient)
	 * 
	 * <p>
	 * Gồm giao dịch refund và refund_fee
	 * </p>
	 */
	protected List<Transaction> getRefundTransaction(TransactionAggregateData transactionAggregateData,
			CalculateFeeData calculateRefundFee) {
		logger.info("Đang tạo gd hoàn & phí hoàn.");
		List<Transaction> result = new ArrayList<Transaction>();
		Date date = new Date();
		if (calculateRefundFee.getMerchantFee() != 0) {
			Long merchantId = transactionRefundRequestService
					.findMerchantIdByUsername(transactionAggregateData.getOrder().getChannel())
					.orElseThrow(() -> new RestException(CommonCode.SYSTEM_ERROR,
							"Không tìm thấy merchant id khi khởi tạo giao dịch thu phí hoàn tiền."));
			Transaction merchantFeeTransaction = new Transaction();
			merchantFeeTransaction.setStatus(TransactionStatus.PENDING);
			merchantFeeTransaction.setParentId(transactionAggregateData.getParentTransaction().getId());
			merchantFeeTransaction.setFromUserId(transactionAggregateData.getParentTransaction().getToUserId());
			merchantFeeTransaction.setToUserId(merchantId);
			merchantFeeTransaction.setAmount(calculateRefundFee.getMerchantFee());
			merchantFeeTransaction.setFee(0l);
			merchantFeeTransaction.setDiscount(0l);
			merchantFeeTransaction.setType(TransactionType.REFUND_FEE.name());
			merchantFeeTransaction.setMethod(transactionAggregateData.getParentTransaction().getMethod());
			merchantFeeTransaction.setBankCode(transactionAggregateData.getParentTransaction().getBankCode());
			merchantFeeTransaction.setTransferType(TransferType.INSTANT.name());
			merchantFeeTransaction.setChannel(transactionAggregateData.getParentTransaction().getChannel());
			merchantFeeTransaction.setRefId(transactionAggregateData.getOrder().getId());
			merchantFeeTransaction.setCreateDate(date);
			merchantFeeTransaction.setUpdateDate(date);
			merchantFeeTransaction.setVerifyCount(0);
			merchantFeeTransaction.setFee(0l);
			merchantFeeTransaction.setFeeType(FeeType.FREE.name());
			result.add(merchantFeeTransaction);
		}

		Transaction refundTransaction = new Transaction();
		refundTransaction.setStatus(TransactionStatus.PENDING);
		refundTransaction.setParentId(transactionAggregateData.getParentTransaction().getId());
		refundTransaction.setFromUserId(transactionAggregateData.getParentTransaction().getToUserId());
		refundTransaction.setToUserId(transactionAggregateData.getParentTransaction().getFromUserId());
		refundTransaction.setAmount(
				transactionAggregateData.getTransactionRefundRequest().getAmount() + calculateRefundFee.getUserFee());
		refundTransaction.setFee(0l);
		refundTransaction.setDiscount(0l);
		refundTransaction.setType(TransactionType.REFUND.name());
		refundTransaction.setMethod(transactionAggregateData.getParentTransaction().getMethod());
		refundTransaction.setBankCode(transactionAggregateData.getParentTransaction().getBankCode());
		refundTransaction.setTransferType(TransferType.INSTANT.name());
		refundTransaction.setChannel(transactionAggregateData.getParentTransaction().getChannel());
		refundTransaction.setRefId(transactionAggregateData.getOrder().getId());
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
		commandExecutorService.asynchronous().execute(
				doNotifyPostApproveTransactionRefundRequest(refundRequest)
		);
		// @formatter:on
	}

	/**
	 * Khởi tạo Refund Request Id sang Bank
	 */
	protected String generateRefundRequestId(TransactionRefundRequest refundRequest) {
		return refundRequest.getId();
	}

	protected RetrieveRefundOutboxEvent createOutboxEvent(TransactionRefundRequest refundRequest) {
		// @formatter:off
		if(enableAutoRetrieveRefund()) {
			try {
				Date date = new Date();
				RetrieveRefundOutboxEvent outboxEvent = 
						RetrieveRefundOutboxEvent.builder()
							.id(CommonUtils.getNumericUUID())
							.traceId(tracer.currentSpan().context().traceIdString())
							.status(OutboxEventStatus.PENDING)
							.data(mapper.writeValueAsString(RetrieveRefundOutboxData.builder().id(refundRequest.getId()).build()))
							.createdTime(date)
							.updatedTime(date)
							.build();
				return outboxEvent;
			} catch (Exception e) {
				throw new RestException(CommonCode.SYSTEM_ERROR, "Hệ thống đang bận, vui lòng thử lại sau.");
			}
		}
		return null;
		// @formatter:on
	}

	protected boolean enableAutoRetrieveRefund() {
		return false;
	}

	// --------------------- COMMAND ---------------------

	/**
	 * Lưu TransactionRefundRequest
	 */
	protected NamedCommand<Void> doPersistTransactionRefundRequest(TransactionRefundRequest refundRequest) {
		return Commands.withName("Persist TransactionRefundRequest[" + refundRequest.getId() + "]").command(() -> {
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
		return Commands.withName("Update TransactionRefundRequest[" + refundRequest.getId() + "] status -> " + status.name()).command(() -> {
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
		return Commands.withName("Check số active refund request với transaction id : " + transactionId).command(() -> {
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
			Transaction parentTransaction) {
		// @formatter:off
		return Commands.withName("Check amount refunded request với transaction id : " + parentTransaction.getId()).command(() -> {
			long refundedAmount = transactionRefundRequestService.getRefundAmountByTransactionAndStatus(parentTransaction.getId(), TransactionRefundStatus.APPROVED);
			long refundableAmount = Math.max(parentTransaction.getAmount() - Optional.ofNullable(parentTransaction.getDiscount()).orElse(0l), 0);
			AssertUtil.isTrue(
					refundedAmount + refundRequest.getAmount() <= refundableAmount, 
					CommonCode.REQUEST_INVALID,
					"Không thể tạo yêu cầu hoàn với số tiền hoàn vượt quá " + (parentTransaction.getAmount() - refundedAmount)
			);
			refundRequest.setScope(refundRequest.getAmount() == refundableAmount ? TransactionRefundScope.ALL : TransactionRefundScope.PARTIAL);
			return null;
		});
		// @formatter:on
	}

	protected NamedCommand<Void> doRefundBills(TransactionRefundRequest refundRequest) {
		return Commands.withName("Hoàn hóa đơn [" + refundRequest.getType().name() + "]").command(() -> {
			List<Transaction> transactions = transactionService.findTransactions(null, refundRequest.getTransactionId(),
					refundRequest.getChannel(), null, TransactionType.PAYMENT, null);
			AssertUtil.notEmpty(transactions, CommonCode.SYSTEM_ERROR, "Không tìm thấy hóa đơn.");

			// @formatter:off
			switch (refundRequest.getType()) {
			case PARTIAL_REVERT:
				Date date = new Date();
				Transaction transaction = new Transaction();
				BeanUtils.copyProperties(transactions.get(0), transaction);
				transaction.setId(null);
				transaction.setAmount(refundRequest.getAmount());
				transaction.setStatus(TransactionStatus.CREATED);
				transaction.setType(TransactionType.REFUND_PARTIAL.name());
				transaction.setToUserId(transactions.get(0).getFromUserId());
				transaction.setFromUserId(transactions.get(0).getToUserId());
				transaction.setCreateDate(date);
				transaction.setUpdateDate(date);
				
				commandExecutorService.transactional().execute(
						paymentCommander.doPersist(transaction),
						paymentCommander.doProcessMoney(transaction)
				);
				return null;
			case REVERT:
				for (Transaction trans : transactions) {
					commandExecutorService.transactional().execute(
							paymentCommander.doRefund(trans)
					);
				}
				return null;
			case REFUND_ONLY:
				return null;
			default:
				throw new RestException(CommonCode.REQUEST_INVALID, "Loại hoàn tiền không hợp lệ.");
			}
			// @formatter:on
		});
	}

	@Deprecated
	protected NamedCommand<Void> doCancelWithProvider(TransactionRefundRequest refundRequest) throws Exception {
		Transaction childTransaction = transactionService
				.findTransaction(null, refundRequest.getTransactionId(), null, null, TransactionType.PAYMENT, null)
				.orElseThrow(() -> new RestException(TransactionCode.TRANSACTION_NOT_FOUND, "Không tìm thấy hóa đơn."));
		return doCancelWithProvider(childTransaction);
	}

	/**
	 * Hủy hóa đơn với nhà cung cấp
	 */
	@Deprecated
	protected NamedCommand<Void> doCancelWithProvider(Transaction childTransaction) throws Exception {
		return Commands.withName("Hủy sang nhà cung cấp Transaction[" + childTransaction.getId() + "]").command(() -> {
			switch (TransactionStatus.valueOf(childTransaction.getStatus())) {
			case APPROVED:
				break;
			case FAILED:
			case REFUNDED:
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
				commandExecutorService.transactional().execute(paymentCommander.doRefund(childTransaction));
				return null;
			case "003": // NOT_FOUND
			case "009": // FEATURE_NOT_AVAILABLE
			case "802": // INVOICE_NOT_FOUND
			case "803": // INVOICE_STATUS_INVALID
				throw new FailureResultRestException(WalletCode.INVOICE_SERVICE_FAILED_RESULT,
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

	protected NamedCommand<Void> doRefundPartial(TransactionRefundRequest refundRequest) throws Exception {
		return Commands.withName("Tạo và xử lý giao dịch hoàn 1 phần.").command(() -> {
			Date date = new Date();
			Transaction childTransaction = transactionService
					.findTransaction(null, refundRequest.getTransactionId(), null, null, TransactionType.PAYMENT, null)
					.orElseThrow(
							() -> new RestException(TransactionCode.TRANSACTION_NOT_FOUND, "Không tìm thấy hóa đơn."));
			Transaction transaction = new Transaction();
			BeanUtils.copyProperties(childTransaction, transaction);
			transaction.setId(null);
			transaction.setAmount(refundRequest.getAmount());
			transaction.setStatus(TransactionStatus.CREATED);
			transaction.setType(TransactionType.REFUND_PARTIAL.name());
			transaction.setToUserId(childTransaction.getFromUserId());
			transaction.setFromUserId(childTransaction.getToUserId());
			transaction.setCreateDate(date);
			transaction.setUpdateDate(date);
			// @formatter:off
			commandExecutorService.transactional().execute(
					paymentCommander.doPersist(transaction),
					paymentCommander.doProcessMoney(transaction)
			);
			// @formatter:on
			return null;
		});
	}

	/**
	 * Hoàn hủy giao dịch với bank
	 */
	protected NamedCommand<Void> doCancelWithBank(TransactionRefundRequest refundRequest) {
		return Commands.withName("Cancel With Bank FAILED [UNIMPLEMENTED].").command(() -> {
			throw new FailureResultRestException(CommonCode.FEATURE_NOT_AVAILABLE,
					"Phương thức thanh toán chưa hỗ trợ hoàn tiền.");
		});
	}

	/**
	 * Hoàn hủy giao dịch với bank
	 */
	protected NamedCommand<Void> doRetrieveCancelResultWithBank(TransactionRefundRequest refundRequest) {
		return Commands.skip("Retrieve Refund Transaction With Bank.");
	}

	/**
	 * Xóa giao dịch hoàn tiền thu phí và cập nhật refundRequest status thành reject
	 */
	protected NamedCommand<Void> doRejectRefundTransaction(TransactionRefundRequest refundRequest,
			TransactionRefundStatus status) throws Exception {
		// @formatter:off
		return Commands.withName("Reject TransactionRefundRequest[" + refundRequest.getId() + "] -> " + status.name()).command(() -> {
			List<Transaction> refundFeeTransactions = getRefundTransaction(refundRequest);
			AssertUtil.notEmpty(
					refundFeeTransactions, 
					CommonCode.SYSTEM_ERROR, 
					"Không tìm thấy Refund Fee Transactions"
			);
			refundRequest.setStatus(TransactionRefundStatus.REJECTED);
			refundRequest.setUpdatedTime(new Date());
			refundRequest.setRefundFeeTransactions(null);

			logger.info("Đang update TransactionRefundRequest[{}].", refundRequest.getId());
			transactionRefundRequestService.save(refundRequest);
			logger.info("Đang delete {} transactions", refundFeeTransactions.size());
			transactionService.deleteTransactions(refundFeeTransactions);
			return null;
		});
		// @formatter:on
	}

	/**
	 * Chuyển status giao dịch hoàn tiền thu phí sang cancel và cập nhật
	 * refundRequest status thành refuse
	 */
	protected NamedCommand<Void> doRefuseRefundTransaction(TransactionRefundRequest refundRequest) throws Exception {
		return Commands.withName("Refuse TransactionRefundRequest[" + refundRequest.getId() + "]").command(() -> {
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
		return Commands.withName("Notify Vcms Post Approve TransactionRefundRequest.").command(() -> {
			vcmsServiceClient.refundRecord(refundRequest.getId(), refundRequest.getTransactionId(), refundRequest.getAmount() + refundRequest.getUserFee());
			return null;
		});
		// @formatter:on
	}

	protected NamedCommand<Void> doPersistOutboxEvent(RetrieveRefundOutboxEvent outboxEvent) {
		// @formatter:off
		return outboxEvent != null ? Commands.withName("Persist RetrieveRefundOutboxEvent[" + outboxEvent.getId() + "]").command(() -> {
			retrieveRefundOutboxEventService.save(outboxEvent);
			return null;
		}) : Commands.skip("Persist RetrieveRefundOutboxEvent");
		// @formatter:on
	}

	protected NamedCommand<Void> doDeleteOutboxEvent(RetrieveRefundOutboxEvent outboxEvent) {
		return outboxEvent != null
				? Commands.withName("Delete RetrieveRefundOutboxEvent[" + outboxEvent.getId() + "]").command(() -> {
					retrieveRefundOutboxEventService.deleteOutboxEvent(outboxEvent.getId());
					return null;
				})
				: Commands.skip("Delete RetrieveRefundOutboxEvent");
	}
}
