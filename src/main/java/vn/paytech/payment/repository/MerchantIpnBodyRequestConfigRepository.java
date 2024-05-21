package vn.paytech.payment.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import vn.paytech.payment.entity.Merchant;
import vn.paytech.payment.entity.MerchantIpnBodyRequestConfig;

public interface MerchantIpnBodyRequestConfigRepository extends JpaRepository<MerchantIpnBodyRequestConfig, Long> {

	// @formatter:off
	@Query(value = "SELECT new vn.paytech.payment.entity.MerchantIpnBodyRequestConfig(m.id, m.key, m.status) FROM MerchantIpnBodyRequestConfig m WHERE (:merchant IS NULL OR m.merchant = :merchant) AND (:status IS NULL OR m.status = :status)")
	List<MerchantIpnBodyRequestConfig> findMerchantIpnBodyRequestConfig(Merchant merchant, String status);
	// @formatter:on
	
}
