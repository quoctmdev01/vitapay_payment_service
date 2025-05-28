package vn.paytech.payment.service.facade.refund;

import java.util.Date;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import vn.paytech.payment.channel.CoreChannel;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JCode.TransactionCode;
import vn.paytech.payment.common.JConstants.BankIssue;
import vn.paytech.payment.common.JConstants.Method;
import vn.paytech.payment.common.JConstants.TransactionType;
import vn.paytech.payment.entity.Transaction;
import vn.paytech.payment.entity.TransactionRefundRequest;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.outbox.refund.RetrieveRefundOutboxData;
import vn.paytech.payment.service.TransactionRefundRequestService;
import vn.paytech.payment.service.TransactionService;
import vn.paytech.payment.service.command.Commands;
import vn.paytech.payment.service.command.executor.service.CommandExecutorService;
import vn.paytech.payment.service.facade.refund.executor.NapasRefundExecutor;
import vn.paytech.payment.service.facade.refund.executor.QrCodeRefundExecutor;
import vn.paytech.payment.service.facade.refund.executor.ZaloPayRefundExecutor;
import vn.paytech.payment.service.facade.refund.executor.international.FptPayRefundExecutor;
import vn.paytech.payment.service.facade.refund.executor.international.MpgsRefundExecutor;
import vn.paytech.payment.service.facade.refund.valueobj.RefundRequest;

@Service
@RequiredArgsConstructor
public class RefundFacade {

	private static final Logger logger = LoggerFactory.getLogger(RefundFacade.class);

	private final TransactionService transactionService;
	private final TransactionRefundRequestService transactionRefundRequestService;
	private final QrCodeRefundExecutor qrCodeRefundExecutor;
	private final NapasRefundExecutor napasRefundExecutor;
	private final MpgsRefundExecutor mpgsRefundExecutor;
	private final FptPayRefundExecutor fptPayRefundExecutor;
	private final ZaloPayRefundExecutor zaloPayRefundExecutor;
	private final CommandExecutorService commandExecutorService;

	@SneakyThrows
	public TransactionRefundRequest requestRefundTransaction(RefundRequest refundRequest, CoreChannel coreChannel) {
		Transaction parentTransaction = transactionService
				.findTransaction(refundRequest.getTransactionId(), null,
						coreChannel.isAdmin() ? null : coreChannel.getConfig().getChannel(), null,
						TransactionType.PAYMENT, null)
				.orElseThrow(() -> new RestException(TransactionCode.TRANSACTION_NOT_FOUND));
		return getRefundExecutor(parentTransaction.getMethod(), parentTransaction.getBankCode())
				.requestRefundTransaction(refundRequest);
	}

	public TransactionRefundRequest confirmRefundTransaction(RefundRequest refundRequest, CoreChannel coreChannel)
			throws Exception {
		// @formatter:off
		TransactionRefundRequest transactionRefundRequest = transactionRefundRequestService
				.findTransactionRefundRequest(null, refundRequest.getRequestId(), coreChannel.isAdmin() ? null : coreChannel.getConfig().getChannel(), null, null)
				.orElseThrow(() -> new RestException(CommonCode.NOT_FOUND, "Không tìm thấy refund request."));

		RefundExecutor executor = getRefundExecutor(transactionRefundRequest.getMethod(), transactionRefundRequest.getBankCode());

		try {
			return executor.confirmRefundTransaction(transactionRefundRequest);
		} catch (RestException e) {
			logger.warn("Có lỗi xảy ra khi confirmRefundTransaction.");
			transactionRefundRequest.setReason(e.getMessage());
			commandExecutorService.transactional().asynchronous().execute(
					Commands.withName("Update TransactionRefundRequest[" + transactionRefundRequest.getId()+"]").command(() -> {
						if(transactionRefundRequestService.updateTransactionRefundRequestStatus(transactionRefundRequest.getId(), transactionRefundRequest.getMessage(), transactionRefundRequest.getReason(), new Date()) != 1) {
							throw new RestException(TransactionCode.TRANSACTION_UPDATE_STATUS_FAILED, "Update TransactionRefundRequest failed.");
						}
						return null;
					})
			);
			throw e;
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
			throw e;
		}
		// @formatter:on
	}

	public TransactionRefundRequest approveRefundTransaction(RefundRequest refundRequest, CoreChannel coreChannel)
			throws Exception {
		// @formatter:off
		TransactionRefundRequest transactionRefundRequest = transactionRefundRequestService
				.findTransactionRefundRequest(null, refundRequest.getRequestId(), coreChannel.isAdmin() ? null : coreChannel.getConfig().getChannel(), null, null)
				.orElseThrow(() -> new RestException(CommonCode.NOT_FOUND, "Không tìm thấy refund request."));
		RefundExecutor executor = getRefundExecutor(transactionRefundRequest.getMethod(), transactionRefundRequest.getBankCode());

		try {
			return executor.approveRefundTransaction(transactionRefundRequest);
		} catch (RestException e) {
			logger.warn("Có lỗi xảy ra khi approveRefundTransaction.");
			transactionRefundRequest.setReason(e.getMessage());
			commandExecutorService.transactional().asynchronous().execute(
					Commands.withName("Update TransactionRefundRequest[" + transactionRefundRequest.getId()+"]").command(() -> {
						if(transactionRefundRequestService.updateTransactionRefundRequestStatus(transactionRefundRequest.getId(), transactionRefundRequest.getMessage(), transactionRefundRequest.getReason(), new Date()) != 1) {
							throw new RestException(TransactionCode.TRANSACTION_UPDATE_STATUS_FAILED, "Update TransactionRefundRequest failed.");
						}
						return null;
					})
			);
			throw e;
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
			throw e;
		}
		// @formatter:on
	}

	public TransactionRefundRequest rejectRefundTransaction(RefundRequest refundRequest, CoreChannel coreChannel)
			throws Exception {
		// @formatter:off
		TransactionRefundRequest transactionRefundRequest = transactionRefundRequestService
				.findTransactionRefundRequest(null, refundRequest.getRequestId(), coreChannel.isAdmin() ? null : coreChannel.getConfig().getChannel(), null, null)
				.orElseThrow(() -> new RestException(CommonCode.NOT_FOUND, "Không tìm thấy refund request."));

		RefundExecutor executor = getRefundExecutor(transactionRefundRequest.getMethod(), transactionRefundRequest.getBankCode());

		try {
			return executor.rejectRefundTransaction(transactionRefundRequest);
		} catch (RestException e) {
			logger.warn("Có lỗi xảy ra khi rejectRefundTransaction.");
			transactionRefundRequest.setReason(e.getMessage());
			commandExecutorService.transactional().asynchronous().execute(
					Commands.withName("Update TransactionRefundRequest[" + transactionRefundRequest.getId()+"]").command(() -> {
						if(transactionRefundRequestService.updateTransactionRefundRequestStatus(transactionRefundRequest.getId(), transactionRefundRequest.getMessage(), transactionRefundRequest.getReason(), new Date()) != 1) {
							throw new RestException(TransactionCode.TRANSACTION_UPDATE_STATUS_FAILED, "Update TransactionRefundRequest failed.");
						}
						return null;
					})
			);
			throw e;
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
			throw e;
		}
		// @formatter:on
	}

	public TransactionRefundRequest executeRefundTransaction(RefundRequest refundRequest, CoreChannel coreChannel)
			throws Exception {
		// @formatter:off
		Transaction parentTransaction = transactionService.findById(refundRequest.getTransactionId());
		RefundExecutor executor = getRefundExecutor(parentTransaction.getMethod(), parentTransaction.getBankCode());
		TransactionRefundRequest transactionRefundRequest = executor.requestRefundTransaction(refundRequest);

		try {
			return executor.executeRefundTransaction(transactionRefundRequest);
		} catch (RestException e) {
			logger.warn("Có lỗi xảy ra khi executeRefundTransaction.");
			transactionRefundRequest.setReason(e.getMessage());
			commandExecutorService.transactional().asynchronous().execute(
					Commands.withName("Update TransactionRefundRequest[" + transactionRefundRequest.getId()+"]").command(() -> {
						if(transactionRefundRequestService.updateTransactionRefundRequestStatus(transactionRefundRequest.getId(), transactionRefundRequest.getMessage(), transactionRefundRequest.getReason(), new Date()) != 1) {
							throw new RestException(TransactionCode.TRANSACTION_UPDATE_STATUS_FAILED, "Update TransactionRefundRequest failed.");
						}
						return null;
					})
			);
			throw e;
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
			throw e;
		}
		// @formatter:on
	}

	public TransactionRefundRequest retrieveRefundTransaction(RefundRequest refundRequest, CoreChannel coreChannel)
			throws Exception {
		// @formatter:off
		TransactionRefundRequest transactionRefundRequest = transactionRefundRequestService
				.findTransactionRefundRequest(null, refundRequest.getRequestId(), coreChannel.isAdmin() ? null : coreChannel.getConfig().getChannel(), null, null)
				.orElseThrow(() -> new RestException(CommonCode.NOT_FOUND));
		RefundExecutor executor = getRefundExecutor(transactionRefundRequest.getMethod(), transactionRefundRequest.getBankCode());
		try {
			return executor.retrieveRefundTransaction(transactionRefundRequest);
		} catch (RestException e) {
			logger.warn("Có lỗi xảy ra khi retrieveRefundTransaction.");
			transactionRefundRequest.setReason(e.getMessage());
			commandExecutorService.transactional().asynchronous().execute(
					Commands.withName("Update TransactionRefundRequest[" + transactionRefundRequest.getId()+"]").command(() -> {
						if(transactionRefundRequestService.updateTransactionRefundRequestStatus(transactionRefundRequest.getId(), transactionRefundRequest.getMessage(), transactionRefundRequest.getReason(), new Date()) != 1) {
							throw new RestException(TransactionCode.TRANSACTION_UPDATE_STATUS_FAILED, "Update TransactionRefundRequest failed.");
						}
						return null;
					})
			);
			throw e;
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
			throw e;
		}
		// @formatter:on
	}

	public TransactionRefundRequest retrieveRefundTransaction(RetrieveRefundOutboxData outboxData) throws Exception {
		// @formatter:off
		logger.info("[REFUND REQUEST] RefundRequest[{}]", outboxData.getId());
		TransactionRefundRequest transactionRefundRequest = transactionRefundRequestService
				.findById(outboxData.getId())
				.orElseThrow(() -> new RestException(CommonCode.NOT_FOUND));
		RefundExecutor executor = getRefundExecutor(transactionRefundRequest.getMethod(), transactionRefundRequest.getBankCode());
		try {
			return executor.retrieveRefundTransaction(transactionRefundRequest);
		} catch (RestException e) {
			logger.warn("Có lỗi xảy ra khi retrieveRefundTransaction.");
			transactionRefundRequest.setReason(e.getMessage());
			commandExecutorService.transactional().asynchronous().execute(
					Commands.withName("Update TransactionRefundRequest[" + transactionRefundRequest.getId()+"]").command(() -> {
						if(transactionRefundRequestService.updateTransactionRefundRequestStatus(transactionRefundRequest.getId(), transactionRefundRequest.getMessage(), transactionRefundRequest.getReason(), new Date()) != 1) {
							throw new RestException(TransactionCode.TRANSACTION_UPDATE_STATUS_FAILED, "Update TransactionRefundRequest failed.");
						}
						return null;
					})
			);
			throw e;
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
			throw e;
		}
		// @formatter:on
	}
	
	@SneakyThrows
	public TransactionRefundRequest retrieveRefundTransaction(String id) {
		// @formatter:off
		TransactionRefundRequest transactionRefundRequest = transactionRefundRequestService
				.findById(id)
				.orElseThrow(() -> new RestException(CommonCode.NOT_FOUND));
		RefundExecutor executor = getRefundExecutor(transactionRefundRequest.getMethod(), transactionRefundRequest.getBankCode());
		try {
			return executor.retrieveRefundTransaction(transactionRefundRequest);
		} catch (RestException e) {
			logger.warn("Có lỗi xảy ra khi retrieveRefundTransaction.");
			transactionRefundRequest.setReason(e.getMessage());
			commandExecutorService.transactional().asynchronous().execute(
					Commands.withName("Update TransactionRefundRequest[" + transactionRefundRequest.getId()+"]").command(() -> {
						if(transactionRefundRequestService.updateTransactionRefundRequestStatus(transactionRefundRequest.getId(), transactionRefundRequest.getMessage(), transactionRefundRequest.getReason(), new Date()) != 1) {
							throw new RestException(TransactionCode.TRANSACTION_UPDATE_STATUS_FAILED, "Update TransactionRefundRequest failed.");
						}
						return null;
					})
			);
			throw e;
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
			throw e;
		}
		// @formatter:on
	}

	protected RefundExecutor getRefundExecutor(String method, String bankCode) {
		switch (Method.valueOf(method)) {
		case QRCODE_VA:
			return qrCodeRefundExecutor;
		case CARD:
		case DOMESTIC_BANK_ACCOUNT_NUMBER:
			return napasRefundExecutor;
		case INTERNATIONAL_CARD:
			switch (BankIssue.valueOf(bankCode)) {
			case MPGS:
				return mpgsRefundExecutor;
			case FPT_PAY:
				return fptPayRefundExecutor;
			default:
				break;
			}
		case ZALOPAY:
			return zaloPayRefundExecutor;
		default:
			break;
		}
		throw new RestException(CommonCode.FEATURE_NOT_AVAILABLE, "Phương thức thanh toán không hỗ trợ hoàn hủy.");
	}

}
