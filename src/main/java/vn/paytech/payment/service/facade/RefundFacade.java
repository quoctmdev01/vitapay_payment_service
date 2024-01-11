package vn.paytech.payment.service.facade;

import java.util.Date;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JConstants.Method;
import vn.paytech.payment.entity.Transaction;
import vn.paytech.payment.entity.TransactionRefundRequest;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.io.refund.RefundRequest;
import vn.paytech.payment.service.TransactionRefundRequestService;
import vn.paytech.payment.service.TransactionService;
import vn.paytech.payment.service.facade.refund.QrCodeRefundExecutor;
import vn.paytech.payment.service.facade.refund.RefundExecutor;

@Service
public class RefundFacade {

	private static final Logger logger = LoggerFactory.getLogger(RefundFacade.class);

	@Autowired
	private TransactionService transactionService;

	@Autowired
	private TransactionRefundRequestService transactionRefundRequestService;

	@Autowired
	private QrCodeRefundExecutor qrCodeRefundExecutor;
	
	public TransactionRefundRequest requestRefundTransaction(RefundRequest refundRequest, String channel)
			throws Exception {
		Transaction parentTransaction = transactionService.findById(refundRequest.getTransactionId());
		return getRefundExecutor(parentTransaction.getMethod()).requestRefundTransaction(refundRequest);
	}

	public TransactionRefundRequest confirmRefundTransaction(RefundRequest refundRequest, String channel)
			throws Exception {
		TransactionRefundRequest transactionRefundRequest = transactionRefundRequestService
				.findById(refundRequest.getRequestId())
				.orElseThrow(() -> new RestException(CommonCode.NOT_FOUND, "Không tìm thấy refund request."));

		RefundExecutor executor = getRefundExecutor(transactionRefundRequest.getMethod());

		try {
			return executor.confirmRefundTransaction(transactionRefundRequest);
		} catch (RestException e) {
			transactionRefundRequest.setReason(e.getMessage());
			transactionRefundRequestService.updateTransactionRefundRequestStatus(transactionRefundRequest.getId(),
					transactionRefundRequest.getMessage(), transactionRefundRequest.getReason(), new Date());
			throw e;
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
			throw e;
		}
	}

	public TransactionRefundRequest approveRefundTransaction(RefundRequest refundRequest, String channel)
			throws Exception {
		TransactionRefundRequest transactionRefundRequest = transactionRefundRequestService
				.findById(refundRequest.getRequestId())
				.orElseThrow(() -> new RestException(CommonCode.NOT_FOUND, "Không tìm thấy refund request."));

		RefundExecutor executor = getRefundExecutor(transactionRefundRequest.getMethod());

		try {
			return executor.approveRefundTransaction(transactionRefundRequest);
		} catch (RestException e) {
			transactionRefundRequest.setReason(e.getMessage());
			transactionRefundRequestService.updateTransactionRefundRequestStatus(transactionRefundRequest.getId(),
					transactionRefundRequest.getMessage(), transactionRefundRequest.getReason(), new Date());
			throw e;
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
			throw e;
		}
	}

	public TransactionRefundRequest rejectRefundTransaction(RefundRequest refundRequest, String channel)
			throws Exception {
		TransactionRefundRequest transactionRefundRequest = transactionRefundRequestService
				.findById(refundRequest.getRequestId())
				.orElseThrow(() -> new RestException(CommonCode.NOT_FOUND, "Không tìm thấy refund request."));

		RefundExecutor executor = getRefundExecutor(transactionRefundRequest.getMethod());

		try {
			return executor.rejectRefundTransaction(transactionRefundRequest);
		} catch (RestException e) {
			transactionRefundRequest.setReason(e.getMessage());
			transactionRefundRequestService.updateTransactionRefundRequestStatus(transactionRefundRequest.getId(),
					transactionRefundRequest.getMessage(), transactionRefundRequest.getReason(), new Date());
			throw e;
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
			throw e;
		}
	}

	public TransactionRefundRequest executeRefundTransaction(RefundRequest refundRequest, String channel)
			throws Exception {
		Transaction parentTransaction = transactionService.findById(refundRequest.getTransactionId());
		RefundExecutor executor = getRefundExecutor(parentTransaction.getMethod());
		TransactionRefundRequest transactionRefundRequest = executor.requestRefundTransaction(refundRequest);

		try {
			return executor.executeRefundTransaction(transactionRefundRequest);
		} catch (RestException e) {
			transactionRefundRequest.setReason(e.getMessage());
			transactionRefundRequestService.updateTransactionRefundRequestStatus(transactionRefundRequest.getId(),
					transactionRefundRequest.getMessage(), transactionRefundRequest.getReason(), new Date());
			throw e;
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
			throw e;
		}
	}

	protected RefundExecutor getRefundExecutor(String method) {
		switch (Method.valueOf(method)) {
		case QRCODE_VA:
			return qrCodeRefundExecutor;
		default:
			break;
		}
		throw new RestException(CommonCode.FEATURE_NOT_AVAILABLE, "Phương thức thanh toán không hỗ trợ hoàn hủy.");
	}

}
