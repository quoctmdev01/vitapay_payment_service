package vn.paytech.payment.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import vn.paytech.payment.entity.MerchantCredential;

public interface MerchantCredentialRepository extends JpaRepository<MerchantCredential, Integer> {

	@Query(value = "SELECT m FROM MerchantCredential m WHERE (:channel IS NULL OR m.channel = :channel) AND (:status IS NULL OR m.status = :status)")
	Optional<MerchantCredential> findMerchantCredential(String channel, String status);

}
