package vn.paytech.payment.service;

import java.util.Date;
import java.util.List;
import java.util.Optional;

import javax.transaction.Transactional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import vn.paytech.payment.common.JConstants.TransactionRefundStatus;
import vn.paytech.payment.entity.Transaction;
import vn.paytech.payment.entity.TransactionRefundRequest;
import vn.paytech.payment.repository.TransactionRefundRequestRepository;

@Service
public class TransactionRefundRequestService {

	@Autowired
	private TransactionRefundRequestRepository transactionRefundRequestRepository;

	public TransactionRefundRequest save(TransactionRefundRequest entity) {
		return transactionRefundRequestRepository.save(entity);
	}

	public Optional<TransactionRefundRequest> findById(String id) {
		return transactionRefundRequestRepository.findById(id);
	}
	
	public Optional<TransactionRefundRequest> findTransactionRefundRequest(String id, String refId, String channel, String method, TransactionRefundStatus status) {
		return transactionRefundRequestRepository.findTransactionRefundRequest(id, refId, channel, method, status);
	}

	/**
	 * Fetch Transactions
	 */
	@Transactional
	public List<Transaction> findRefundFeeTransactions(String requestId) {
		return transactionRefundRequestRepository.findRefundFeeTransactions(requestId);
	}

	@Transactional
	public int updateTransactionRefundRequestStatus(String id, TransactionRefundStatus status, String message,
			String reason, int reload, Date updateDate) {
		return transactionRefundRequestRepository.updateTransactionRefundRequestStatus(id, status, message, reason,
				reload, updateDate);
	}

	@Transactional
	public int updateTransactionRefundRequestStatus(String id, TransactionRefundStatus status,
			TransactionRefundStatus currentStatus, String message, String reason, int reload, Date updateDate) {
		return transactionRefundRequestRepository.updateTransactionRefundRequestStatus(id, status, currentStatus,
				message, reason, reload, updateDate);
	}

	@Transactional
	public int updateTransactionRefundRequestStatus(String id, String message, String reason, Date updateDate) {
		return transactionRefundRequestRepository.updateTransactionRefundRequestStatus(id, message, reason, updateDate);
	}

	public int getActiveRefundRequestCount(String transactionId) {
		return transactionRefundRequestRepository.getActiveRefundRequestCount(transactionId);
	}

	public long getRefundAmountByTransactionAndStatus(String transactionId, TransactionRefundStatus status) {
		return transactionRefundRequestRepository.getRefundAmountByTransactionAndStatus(transactionId, status);
	}

	public Optional<Long> findMerchantIdByUsername(String username) {
		return transactionRefundRequestRepository.findMerchantIdByUsername(username);
	}

}
