package vn.paytech.provider.gateway.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import vn.paytech.provider.gateway.entity.Payment;

@Repository
@Transactional
public interface PaymentRepository extends JpaRepository<Payment, String> {

}
