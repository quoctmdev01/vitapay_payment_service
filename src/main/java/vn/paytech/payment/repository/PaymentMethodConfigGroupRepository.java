/**
 * 
 */
package vn.paytech.payment.repository;

import java.util.List;
import java.util.Optional;

import javax.transaction.Transactional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import vn.paytech.payment.common.JConstants.Method;
import vn.paytech.payment.entity.PaymentMethodConfigGroup;

/**
 * @author Admin
 *
 */
@Transactional
public interface PaymentMethodConfigGroupRepository extends JpaRepository<PaymentMethodConfigGroup, Long> {

	@Query(value = "select p from PaymentMethodConfigGroup p where p.merchantId = :merchantId and p.active = :active")
	List<PaymentMethodConfigGroup> findPaymentMethodGroups(Long merchantId, int active);
	
	@Query(value = "SELECT p FROM PaymentMethodConfigGroup p WHERE p.merchantId = :merchantId and p.paymentMethod = :paymentMethod")
	Optional<PaymentMethodConfigGroup> findPaymentMethodConfigGroup(Long merchantId, Method paymentMethod);
	
}
