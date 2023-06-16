package vn.paytech.payment.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import vn.paytech.payment.entity.Payment;

@Repository
@Transactional
public interface PaymentRepository extends JpaRepository<Payment, String> {

	Optional<Payment> findByOrderId(String id);

}
