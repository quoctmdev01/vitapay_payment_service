package vn.paytech.payment.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import vn.paytech.payment.entity.Order;

@Repository
@Transactional
public interface OrderRepository extends JpaRepository<Order, String> {

}
