package vn.paytech.payment.repository;

import java.util.List;

import javax.transaction.Transactional;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.PagingAndSortingRepository;

import vn.paytech.payment.entity.DiscountLocked;

/**
 * @paytech.vn
 */
@Transactional
public interface DiscountLockedRepository extends PagingAndSortingRepository<DiscountLocked, Long> {

	@Query(value="select * from wallet_schema.discount_locked where code=:giftCode order by id desc", nativeQuery=true)
	List<DiscountLocked> findByCode(String giftCode);

}
