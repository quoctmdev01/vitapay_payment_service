package vn.paytech.payment.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import vn.paytech.payment.entity.Merchant;

public interface MerchantRepository extends JpaRepository<Merchant, Long> {

	@Query(value = "SELECT m FROM Merchant m WHERE (:id IS NULL OR m.id = :id) AND (:channel IS NULL OR m.channel = :channel) AND (:status IS NULL OR m.status = :status)")
	Optional<Merchant> findMerchant(Long id, String channel, String status);
	
	@Query(value = "SELECT m FROM Merchant m WHERE :status IS NULL OR m.status = :status")
	List<Merchant> findMerchants(String status);
	 
}
