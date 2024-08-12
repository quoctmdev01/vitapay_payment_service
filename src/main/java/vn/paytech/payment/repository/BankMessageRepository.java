package vn.paytech.payment.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import vn.paytech.payment.entity.BankMessage;

public interface BankMessageRepository extends JpaRepository<BankMessage, Long> {

	@Query(value = "SELECT b FROM BankMessage b WHERE UPPER(b.bankCode) = UPPER(:bankCode) AND b.bankResponseCode = :bankResponseCode AND (:status IS NULL OR b.status = :status)")
	Optional<BankMessage> findBankMessage(String bankCode, String bankResponseCode, String status);

}
