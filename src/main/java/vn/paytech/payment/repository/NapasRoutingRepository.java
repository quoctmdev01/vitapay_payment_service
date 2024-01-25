package vn.paytech.payment.repository;

import vn.paytech.payment.entity.NapasRouting;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface NapasRoutingRepository extends JpaRepository<NapasRouting, Integer> {

	@Query(value = "SELECT n FROM NapasRouting n WHERE (:channel IS NULL OR UPPER(n.channel) = UPPER(:channel)) AND (UPPER(:providerCode) IS NULL OR UPPER(n.providerCode) = UPPER(:providerCode))")
	Optional<NapasRouting> findNapasRouting(String channel, String providerCode);
	
}
