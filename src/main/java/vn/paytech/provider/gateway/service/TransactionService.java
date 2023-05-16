package vn.paytech.provider.gateway.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import vn.paytech.provider.gateway.entity.Transaction;
import vn.paytech.provider.gateway.io.TransactionCreateRequest;
import vn.paytech.provider.gateway.repository.TransactionRepository;

@Service
public class TransactionService {
	@Autowired
	private TransactionRepository transactionRepository;

	public Transaction create(TransactionCreateRequest request) {
		Transaction transaction = new Transaction(request);
		return save(transaction);
	}
	
	public Transaction save(Transaction transaction) {
		return transactionRepository.save(transaction);
	}
}
