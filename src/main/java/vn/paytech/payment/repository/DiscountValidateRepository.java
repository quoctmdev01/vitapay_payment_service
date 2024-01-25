package vn.paytech.payment.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import vn.paytech.payment.entity.DiscountValidate;

@Repository
public interface DiscountValidateRepository extends JpaRepository<DiscountValidate, Long> {	
	@Query("SELECT d FROM DiscountValidate d WHERE UPPER(d.providerName) = ?1 AND UPPER(d.channel) = ?2 AND d.status = ?3")
	List<DiscountValidate> findByProviderNameAndChannelAndStatus(String providerName, String channel, String status);

	@Query("SELECT d FROM DiscountValidate d WHERE UPPER(d.channel) = ?1 AND d.status = ?2")
	List<DiscountValidate> findByChannelAndStatus(String channel, String status);
}

