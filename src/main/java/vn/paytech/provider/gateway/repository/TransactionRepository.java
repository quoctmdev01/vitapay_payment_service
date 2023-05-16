package vn.paytech.provider.gateway.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import vn.paytech.provider.gateway.entity.Transaction;


@Transactional
public interface TransactionRepository extends JpaRepository<Transaction, String> {
	
}
