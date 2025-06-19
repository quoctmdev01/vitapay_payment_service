package vn.paytech.payment.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import vn.paytech.payment.entity.BankMessage;

/**
 * @author paytechdev
 *
 */
@Repository
public interface BankMessageRepository extends JpaRepository<BankMessage, Integer> {
	
	BankMessage findByBankCodeAndBankResponseCode(String bankCode, String bankResponseCode);
	Optional<BankMessage> findByBankCodeAndBankResponseCodeAndStatus(String bankCode, String bankResponseCode, String status);
	BankMessage findByBankCodeAndBankResponseCodeAndType(String bankCode, String bankResponseCode, String type);
	Optional<BankMessage> findFirstByBankCodeAndBankResponseCode(String bankName, String bankResponseCode);

	@Query(value = "SELECT b FROM BankMessage b WHERE UPPER(b.bankCode) = UPPER(:bankCode) AND b.bankResponseCode = :bankResponseCode AND (:status IS NULL OR b.status = :status)")
	Optional<BankMessage> findBankMessage(String bankCode, String bankResponseCode, String status);

}
