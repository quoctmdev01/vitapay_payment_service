/**
 * 
 */
package vn.paytech.payment.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import vn.paytech.payment.entity.PaymentMethodConfig;

/**
 * @author Admin
 *
 */
@Repository
public interface PaymentMethodConfigRepository extends JpaRepository<PaymentMethodConfig, Long> {

	@Query(value = "select p from PaymentMethodConfig p where p.paymentMethod = :paymentMethod")
	Optional<PaymentMethodConfig> findByPaymentMethodCode(String paymentMethod);

	@Query(value = "SELECT p FROM PaymentMethodConfig p WHERE p.active = :active")
	List<PaymentMethodConfig> findPaymentMethodConfigs(int active);
	
}
