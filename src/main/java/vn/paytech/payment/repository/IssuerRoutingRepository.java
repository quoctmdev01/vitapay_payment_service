package vn.paytech.payment.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import vn.paytech.payment.entity.IssuerRouting;

public interface IssuerRoutingRepository extends JpaRepository<IssuerRouting, Integer> {
	
	// @formatter:off
	@Query(value = 
		"SELECT router FROM merchant_schema.issuer_routing r " + 
		"WHERE (:code IS NULL OR :code like code || '%') " + 
		"AND (channel = :channel OR channel IS NULL) " +
		"AND UPPER(provider_code) = UPPER(:providerCode) " +
		"AND status = :status " +
		"order by channel asc, LENGTH(code) desc limit 1", nativeQuery = true)
	Optional<String> findIssuerRouter(String code, String providerCode, String channel, String status);
	// @formatter:on
	
}
