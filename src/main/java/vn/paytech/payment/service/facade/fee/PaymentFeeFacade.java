package vn.paytech.payment.service.facade.fee;

import vn.paytech.payment.io.fee.CalculatePaymentFeeRequest;
import vn.paytech.payment.io.fee.MerchantCalculatePaymentFeeRequest;
import vn.paytech.payment.service.facade.fee.io.CalculateFeeData;

public interface PaymentFeeFacade extends FeeCalculator {

	CalculateFeeData calculateFee(CalculatePaymentFeeRequest request);
	
	CalculateFeeData calculateFee(MerchantCalculatePaymentFeeRequest request, String channel);
	
}
