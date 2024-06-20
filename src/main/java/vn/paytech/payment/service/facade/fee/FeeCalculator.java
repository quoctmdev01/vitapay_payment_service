package vn.paytech.payment.service.facade.fee;

import vn.paytech.payment.common.JConstants.Method;
import vn.paytech.payment.service.facade.fee.io.CalculateFeeData;

public interface FeeCalculator {

	CalculateFeeData calculateFee(long amount, long discount, Method method, String channel);

}
