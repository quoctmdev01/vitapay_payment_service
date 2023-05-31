package vn.paytech.provider.gateway.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import vn.paytech.provider.gateway.entity.Wallet;

@Repository
@Transactional
public interface WalletRepository extends JpaRepository<Wallet, Long> {
	@Query(value = "call wallet_schema.update_balance(:total,:wallet_id,:transaction_id, 0)", nativeQuery = true)
	int updateBalanceProc(@Param("total") Long total, @Param("wallet_id") Long walletId, @Param("transaction_id") String transactionId);
}
