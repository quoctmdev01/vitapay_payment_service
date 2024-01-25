package vn.paytech.payment.service.facade.fee;

import vn.paytech.payment.service.facade.fee.io.CalculatePaymentFee;

public interface PaymentFeeCalculator {

	CalculatePaymentFee calculatePaymentFee(long amount, long discount, String method, String channel);

}
