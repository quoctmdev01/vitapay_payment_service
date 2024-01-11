package vn.paytech.payment.service.facade.refund;

import java.util.Date;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import vn.paytech.payment.client.EMoneyServiceClient;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JCode.ProviderCode;
import vn.paytech.payment.common.JCode.TransactionCode;
import vn.paytech.payment.common.JConstants.Method;
import vn.paytech.payment.common.JConstants.TransactionRefundStatus;
import vn.paytech.payment.common.JConstants.TransactionRefundType;
import vn.paytech.payment.common.JConstants.TransactionStatus;
import vn.paytech.payment.common.JConstants.TransactionType;
import vn.paytech.payment.entity.Payment;
import vn.paytech.payment.entity.Transaction;
import vn.paytech.payment.entity.TransactionRefundRequest;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.exception.result.FailedResultRestException;
import vn.paytech.payment.exception.result.PendingResultRestException;
import vn.paytech.payment.io.emoney.RefundVAResponse;
import vn.paytech.payment.io.vitapay.ConfirmRefundTransactionRequest;
import vn.paytech.payment.io.vitapay.ExecuteRefundTransactionRequest;
import vn.paytech.payment.service.PaymentService;
import vn.paytech.payment.service.command.Command;
import vn.paytech.payment.service.command.NamedCommand;
import vn.paytech.payment.utils.AssertUtil;

/**
 * Facade phuc vu transaction
 */
@Service
public class QrCodeRefundExecutor extends DefaultRefundExecutor {

	private static final Logger logger = LoggerFactory.getLogger(QrCodeRefundExecutor.class);

	@Autowired
	private PaymentService paymentService;
	
	@Autowired
	private EMoneyServiceClient emoneyServiceClient;

	// --------------------------------------------------

	public TransactionRefundRequest confirmRefundTransaction(ConfirmRefundTransactionRequest confirmRequest)
			throws Exception {
		TransactionRefundRequest refundRequest = transactionRefundRequestService.findById(confirmRequest.getRequestId())
				.orElseThrow(() -> new RestException(CommonCode.NOT_FOUND, "Không tìm thấy refund request."));
		// @formatter:off
		AssertUtil.isTrue(
				refundRequest.getMethod().equals(Method.QRCODE_VA.name()), 
				CommonCode.REQUEST_INVALID,
				"Refund Request không phải là QRCODE_VA."
		);
		// @formatter:on
		try {
			return confirmRefundTransaction(refundRequest);
		} catch (RestException e) {
			refundRequest.setReason(e.getMessage());
			transactionRefundRequestService.updateTransactionRefundRequestStatus(refundRequest.getId(),
					refundRequest.getMessage(), refundRequest.getReason(), new Date());
			throw e;
		}
	}
	
	@Override
	public TransactionRefundRequest confirmRefundTransaction(TransactionRefundRequest refundRequest) throws Exception {
		Transaction childTransaction = null;

		switch (refundRequest.getStatus()) {
		case CREATED:
			// @formatter:off
			commandExecutorService.transactionalExecute(
					doUpdateTransactionRefundRequest(refundRequest, TransactionRefundStatus.CONFIRMED)
			);
			// @formatter:on
		case CONFIRMED:
			if (refundRequest.getType() == TransactionRefundType.REVERT) {
				childTransaction = transactionService
						.findTransaction(refundRequest.getTransactionId(), TransactionType.PAYMENT, null)
						.orElseThrow(() -> new RestException(TransactionCode.TRANSACTION_NOT_FOUND, "Không tìm thấy hóa đơn."));
			}
			// @formatter:off
			try {
				commandExecutorService.transactionalExecute(
						doUpdateTransactionRefundRequest(refundRequest, TransactionRefundStatus.PENDING),
						refundRequest.getType() == TransactionRefundType.REVERT ? doCancelWithProvider(childTransaction) : Command.skip("Cancel with provider"),
						refundRequest.getType() == TransactionRefundType.REVERT ? paymentCommander.doUpdateTransactionStatus(childTransaction, TransactionStatus.REFUNDED) : Command.skip("Update child transaction status -> REFUNDED")
				);
			} catch (FailedResultRestException e) {
				commandExecutorService.transactionalExecute(
						doUpdateTransactionRefundRequest(refundRequest, TransactionRefundStatus.FAILED)
				);
				throw new RestException(ProviderCode.PROVIDER_FAILED_RESULT, "Hủy sang nhà cung cấp thất bại.");
			}
			// @formatter:on
		case PENDING:
			Payment payment = paymentService.findById(refundRequest.getTransactionId());
			// @formatter:off
			try {
				commandExecutorService.transactionalExecute(
						doUpdateTransactionRefundRequest(refundRequest, TransactionRefundStatus.WAITING_APPROVE),
						doRequestEmoney(refundRequest, payment)
				);
			} catch (FailedResultRestException e) {
				commandExecutorService.transactionalExecute(
						doUpdateTransactionRefundRequest(refundRequest, TransactionRefundStatus.REJECTING)
				);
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
	public TransactionRefundRequest approveRefundTransaction(ExecuteRefundTransactionRequest executeRequest)
			throws Exception {
		TransactionRefundRequest refundRequest = transactionRefundRequestService.findById(executeRequest.getRequestId())
				.orElseThrow(() -> new RestException(CommonCode.NOT_FOUND, "Không tìm thấy refund request."));

		// @formatter:off
		AssertUtil.isTrue(
				refundRequest.getMethod().equals(Method.QRCODE_VA.name()), 
				CommonCode.REQUEST_INVALID,
				"Refund Request không phải là QRCODE_VA."
		);
		// @formatter:on
		try {
			return approveRefundTransaction(refundRequest, executeRequest);
		} catch (RestException e) {
			refundRequest.setReason(e.getMessage());
			transactionRefundRequestService.updateTransactionRefundRequestStatus(refundRequest.getId(),
					refundRequest.getMessage(), refundRequest.getReason(), new Date());
			throw e;
		}
	}

	public TransactionRefundRequest approveRefundTransaction(TransactionRefundRequest refundRequest,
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
			commandExecutorService.transactionalExecute(
					doRefuseRefundTransaction(refundRequest)
			);
			// @formatter:on

			return refundRequest;
		default:
			logger.info("ExecuteRefundTransactionRequest status invalid : {}", refundRequest.getStatus());
			throw new RestException(CommonCode.REQUEST_INVALID);
		}

		return approveRefundTransaction(refundRequest);
	}
	// --------------------------------------------------

	public TransactionRefundRequest rejectRefundTransaction(ConfirmRefundTransactionRequest executeRequest)
			throws Exception {
		TransactionRefundRequest refundRequest = transactionRefundRequestService.findById(executeRequest.getRequestId())
				.orElseThrow(() -> new RestException(CommonCode.NOT_FOUND, "Không tìm thấy refund request."));
		// @formatter:off
		AssertUtil.isTrue(
				refundRequest.getMethod().equals(Method.QRCODE_VA.name()), 
				CommonCode.REQUEST_INVALID,
				"Refund Request không phải là QRCODE_VA."
		);
		// @formatter:on
		return rejectRefundTransaction(refundRequest);
	}

	public TransactionRefundRequest rejectRefundTransaction(TransactionRefundRequest refundRequest) throws Exception {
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

	// --------------------------------------------------

	/**
	 * Request sang emoney
	 */
	private NamedCommand<Void> doRequestEmoney(TransactionRefundRequest refundRequest, Payment payment) {
		return Command.withName("Request Emoney").command(() -> {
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
				return null;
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

		});
	}

}
