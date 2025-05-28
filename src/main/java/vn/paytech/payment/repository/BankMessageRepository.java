package vn.paytech.payment.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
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
}
