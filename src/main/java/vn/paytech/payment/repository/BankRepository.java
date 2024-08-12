package vn.paytech.payment.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import vn.paytech.payment.entity.Bank;

public interface BankRepository extends JpaRepository<Bank, Long> {

	@Query(value = "SELECT b FROM Bank b WHERE b.code = :code")
	Optional<Bank> findBank(String code);

}
