package vn.paytech.provider.gateway.repository;

import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.transaction.annotation.Transactional;

import vn.paytech.provider.gateway.entity.Payment;

@Transactional
public interface PaymentRepository extends PagingAndSortingRepository<Payment, String> {

}
