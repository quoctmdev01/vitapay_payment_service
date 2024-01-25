/**
 * 
 */
package vn.paytech.payment.service;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import vn.paytech.payment.entity.DiscountLocked;
import vn.paytech.payment.repository.DiscountLockedRepository;

/**
 * @author paytechdev
 *
 */
@Service
public class DiscountLockedService {
	private static final Logger log = LoggerFactory.getLogger(DiscountLockedService.class);

	@Autowired
	private DiscountLockedRepository voucherLockedRepository;

	public DiscountLockedService() {

	}

	public DiscountLocked save(DiscountLocked item) {
		return voucherLockedRepository.save(item);
	}

	public List<DiscountLocked> findByCode(String giftCode) {
		return voucherLockedRepository.findByCode(giftCode);
	}

}
