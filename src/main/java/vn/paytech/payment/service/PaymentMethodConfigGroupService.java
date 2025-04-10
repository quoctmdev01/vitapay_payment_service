/**
 * 
 */
package vn.paytech.payment.service;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import vn.paytech.payment.common.JConstants.Method;
import vn.paytech.payment.entity.PaymentMethodConfigGroup;
import vn.paytech.payment.repository.PaymentMethodConfigGroupRepository;

/**
 * @author Admin
 *
 */
@Service
@RequiredArgsConstructor
public class PaymentMethodConfigGroupService {

	protected final PaymentMethodConfigGroupRepository paymentMethodConfigGroupRepository;

	public List<PaymentMethodConfigGroup> getActivePaymentMethodConfigGroups(Long merchantId) {
		return paymentMethodConfigGroupRepository.findPaymentMethodGroups(merchantId, 1);
	}
	
	public Optional<PaymentMethodConfigGroup> findPaymentMethodConfigGroup(Long merchantId, Method paymentMethod) {
		return paymentMethodConfigGroupRepository.findPaymentMethodConfigGroup(merchantId, paymentMethod);
	}
	
}
