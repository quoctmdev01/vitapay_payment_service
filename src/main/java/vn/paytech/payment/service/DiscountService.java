/**
 * 
 */
package vn.paytech.payment.service;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import vn.paytech.payment.entity.Discount;
import vn.paytech.payment.entity.DiscountConfig;
import vn.paytech.payment.repository.DiscountConfigRepository;
import vn.paytech.payment.repository.DiscountRepository;

/**
 * @author paytechdev
 *
 */
@Service
public class DiscountService {

	@Autowired
	private DiscountRepository discountRepository;

	@Autowired
	private DiscountConfigRepository discountConfigeRepository;

	public DiscountService() {

	}
	
	public List<Discount> findByGiftCodeTxnApproved(String giftCode) {
		return discountRepository.findByGiftCodeTxnApproved(giftCode);
	}

	public Discount findByProviderCodeAndProviderServiceAndMerchantId(String providerCode, String serviceProvider) {
		String currentDate = new SimpleDateFormat("yyyy-MM-dd").format(new Date());
		return discountRepository.findByProviderCodeAndProviderServiceAndMerchantId(providerCode, serviceProvider,
				currentDate);
	}

	public Discount findOne(long id) {
		Optional<Discount> findById = discountRepository.findById(id);
		if (findById.isPresent()) {
			return findById.get();
		} else {
			return null;
		}
	}

	public Discount save(Discount discount) {
		return discountRepository.save(discount);
	}

	public void delete(long id) {
		discountRepository.deleteById(id);
	}

	public Discount findByOrderIdAndGiftCodeAndStatus(String orderId, String giftCode, String status) {
		return discountRepository.findByOrderIdAndGiftCodeAndStatus(orderId, giftCode, status);
	}

	public Page<Discount> filterAll(String fromDate, String toDate, Pageable pageable) {
		return discountRepository.filterAll(fromDate, toDate, pageable);
	}

	public DiscountConfig getConfigByMerchantAndDate(String merchant, String currentDate) {
		return discountConfigeRepository.findByMerchantAndDate(merchant, currentDate);
	}

	public DiscountConfig saveConfig(DiscountConfig config) {
		config = discountConfigeRepository.save(config);
		return config;
	}

	public int updateBalance(Long amount, Long id) {
		return discountConfigeRepository.updateBalance(amount, id);
	}

}
