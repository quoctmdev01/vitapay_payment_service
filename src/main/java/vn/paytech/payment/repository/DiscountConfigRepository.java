package vn.paytech.payment.repository;

import java.util.Optional;

import javax.transaction.Transactional;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.PagingAndSortingRepository;

import vn.paytech.payment.entity.DiscountConfig;

/**
 * @paytech.vn
 */
@Transactional
public interface DiscountConfigRepository extends PagingAndSortingRepository<DiscountConfig, Long> {

	@Query(value = "SELECT d FROM DiscountConfig d where d.merchant = ?1 "
			+ "and d.fromDate <= TO_DATE(?2,'yyyy-mm-dd hh24:mi:ss') "
			+ "and d.endDate >= TO_DATE(?2,'yyyy-mm-dd hh24:mi:ss') and status = 'ACTIVE'")
	DiscountConfig findByMerchantAndDate(String merchant, String currentDate);
	
	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Transactional
	@Query(value="UPDATE wallet_schema.discount_config set balance = (balance + :amount) WHERE id = :id", nativeQuery=true)
	int updateBalance(Long amount, Long id);
	

	public Optional<DiscountConfig> findById(long id);
	
	
}
