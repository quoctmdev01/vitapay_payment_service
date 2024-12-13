package vn.paytech.payment.repository;

import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.stereotype.Repository;

import vn.paytech.payment.entity.TransactionFeeConfig;

@Repository
public interface TransactionFeeConfigRepository extends PagingAndSortingRepository<TransactionFeeConfig, String> {
	// Begin 2021-12-15 PAYT-7 AnhLv - phí rút tiền ví
	TransactionFeeConfig findByTransactionTypeAndMerchantAndStatus(String transactionType, String merchant, String status);
	// End
}
