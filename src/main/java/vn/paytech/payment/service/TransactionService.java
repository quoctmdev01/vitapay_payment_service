package vn.paytech.payment.service;

import java.util.Date;
import java.util.List;
import java.util.Optional;

import javax.transaction.Transactional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;

import lombok.extern.slf4j.Slf4j;
import vn.paytech.payment.common.JCode.TransactionCode;
import vn.paytech.payment.common.JConstants.Method;
import vn.paytech.payment.common.JConstants.TransactionStatus;
import vn.paytech.payment.common.JConstants.TransactionType;
import vn.paytech.payment.entity.Transaction;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.exception.SaveDataException;
import vn.paytech.payment.io.TransactionCreateRequest;
import vn.paytech.payment.repository.TransactionRepository;
import vn.paytech.payment.service.facade.refund.valueobj.TransactionAggregateProjection;

@Service
@Slf4j
public class TransactionService {

	@Autowired
	private TransactionRepository transactionRepository;

	public Transaction create(TransactionCreateRequest request) {
		Transaction transaction = new Transaction(request);
		return save(transaction);
	}

	public Transaction save(Transaction transaction) {
		try {
			return transactionRepository.save(transaction);
		} catch (DataAccessException e) {
			log.error("Lỗi khi lưu dữ liệu transaction: " + e.getMessage(), e);
			throw new SaveDataException("Lỗi cập nhật trạng thái giao dịch! Vui lòng thử lại!");
		}
	}

	public Transaction findById(String id) {
		Optional<Transaction> optionalTransaction = transactionRepository.findById(id);
		return optionalTransaction.orElseThrow(
				() -> new RestException(TransactionCode.TRANSACTION_NOT_FOUND, "Không tìm thấy giao dịch"));
	}

	public List<TransactionAggregateProjection> findTransactionAggregateProjection(String orderId, String parentId,
			TransactionType type, Method method, String channel) {
		return transactionRepository.findTransactionAggregateProjection(orderId, parentId,
				type != null ? type.name() : null, method != null ? method.name() : null, channel);
	}

	public List<Transaction> findByParentId(String parentId) {
		List<Transaction> transactions = transactionRepository.findByParentId(parentId);
		return transactions;
	}

	public Optional<Transaction> findTransaction(String id, String parentId, String channel, Method method,
			TransactionType type, TransactionStatus status) {
		return transactionRepository.findTransaction(id, parentId, channel, method == null ? null : method.name(),
				type == null ? null : type.name(), status == null ? null : status.name());
	}

	public List<Transaction> findTransactions(String id, String parentId, String channel, Method method, TransactionType type, TransactionStatus status) {
		return transactionRepository.findTransactions(id, parentId, channel, method == null ? null : method.name(), type == null ? null : type.name(), status == null ? null : status.name());
	}

	@Transactional
	public int updateTransactionStatus(String id, TransactionStatus status, Date updateDate) {
		return transactionRepository.updateTransactionStatus(id, status.name(), updateDate);
	}

	@Transactional
	public int updateTransactionStatus(String id, TransactionStatus status, TransactionStatus currentStatus,
			Date updateDate) {
		return transactionRepository.updateTransactionStatus(id, status.name(), currentStatus.name(), updateDate);
	}

	public void deleteTransactions(List<Transaction> transactions) {
		transactionRepository.deleteAll(transactions);
	}
	
	public List<Transaction> findRetryableTransactions(String status, Date retryableTime, int reloadCount) {
		return transactionRepository.findRetryableTransactions(status, retryableTime, reloadCount);
	}
	
	public int updateReload(String id,  Date reloadTime, int reloadCount, int currentCount) {
		return transactionRepository.updateReload(id, reloadTime, reloadCount, currentCount);
	}

}
