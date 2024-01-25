package vn.paytech.payment.service.facade.fee;

import vn.paytech.payment.io.fee.CalculatePaymentFeeRequest;
import vn.paytech.payment.service.facade.fee.io.CalculatePaymentFee;

public interface PaymentFeeFacade extends PaymentFeeCalculator {

	CalculatePaymentFee calculatePaymentFee(CalculatePaymentFeeRequest request);
	
}
