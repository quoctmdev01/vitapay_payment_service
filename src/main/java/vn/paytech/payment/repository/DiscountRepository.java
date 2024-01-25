package vn.paytech.payment.repository;

import java.util.List;
import java.util.Optional;

import javax.transaction.Transactional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.PagingAndSortingRepository;

import vn.paytech.payment.entity.Discount;

/**
 * @paytech.vn
 */
@Transactional
public interface DiscountRepository extends PagingAndSortingRepository<Discount, Long> {

	@Query(value = "SELECT d.* FROM wallet_schema.promotions p join wallet_schema.discount d on p.code = d.gift_code join wallet_schema.transaction t on d.order_id = t.ref_id"
			  			+ " WHERE 1 = 1"
					    + " AND t.parent_id is null"
			  			+ " AND t.status = 'APPROVED'"
						+ " AND p.code = ?1", nativeQuery = true)
	public List<Discount> findByGiftCodeTxnApproved(String giftCode);
	
	@Query(value = "SELECT d FROM Discount d where providerCode = :providerCode and serviceProvider = :serviceProvider "
			+ "and fromDate <= TO_DATE(:currentDate,'yyyy-mm-dd') "
			+ "and endDate >= TO_DATE(:currentDate,'yyyy-mm-dd') and status = 'ACTIVE'")
	Discount findByProviderCodeAndProviderServiceAndMerchantId(String providerCode, String serviceProvider, String currentDate);
	
	
	public Optional<Discount> findById(long id);
	
	public Discount findByOrderIdAndGiftCodeAndStatus(String orderId, String giftCode, String status);
	
	@Query(value = "SELECT t FROM Discount t where 1 = 1 "
			+ "and (?1 is null OR length(?1)=0 OR t.createDate >= TO_DATE(?1,'yyyy-mm-dd hh24:mi:ss')) "
			+ "and (?2 is null OR length(?2)=0 OR t.createDate <= TO_DATE(?2,'yyyy-mm-dd hh24:mi:ss')) ")
	public Page<Discount> filterAll(String fromDate, String toDate, Pageable paging);
	
}
