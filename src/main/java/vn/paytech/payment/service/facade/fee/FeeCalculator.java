package vn.paytech.payment.service.facade.fee;

import vn.paytech.payment.service.facade.fee.io.CalculateFeeData;

public interface FeeCalculator {

	CalculateFeeData calculateFee(long amount, long discount, String method, String channel);

}
