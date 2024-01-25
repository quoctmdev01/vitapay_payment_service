package vn.paytech.payment.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import vn.paytech.payment.entity.NapasPayment;

public interface NapasPaymentRepository extends JpaRepository<NapasPayment, String> {

}
