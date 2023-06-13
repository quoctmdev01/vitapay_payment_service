package vn.paytech.provider.gateway.service;

import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;

import lombok.extern.slf4j.Slf4j;
import vn.paytech.provider.gateway.common.JCode.TransactionCode;
import vn.paytech.provider.gateway.common.JCode.WalletCode;
import vn.paytech.provider.gateway.entity.Transaction;
import vn.paytech.provider.gateway.exception.RestException;
import vn.paytech.provider.gateway.exception.SaveDataException;
import vn.paytech.provider.gateway.io.TransactionCreateRequest;
import vn.paytech.provider.gateway.repository.TransactionRepository;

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
		return optionalTransaction.orElseThrow(() -> new RestException(TransactionCode.TRANSACTION_NOT_FOUND.code, "Không tìm thấy giao dịch"));
	}

	public List<Transaction> findByParentId(String parentId) {
		List<Transaction> transactions = transactionRepository.findByParentId(parentId);
		return transactions;
	}
}
