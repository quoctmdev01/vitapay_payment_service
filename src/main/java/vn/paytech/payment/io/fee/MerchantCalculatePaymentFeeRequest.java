package vn.paytech.payment.io.fee;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JConstants.Method;
import vn.paytech.payment.exception.RestException;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MerchantCalculatePaymentFeeRequest {

	@Min(value = 1, message = "Amount invalid")
	private long amount;
	
	@NotBlank(message = "Method is required.")
	private String method;

	public Method getPaymentMethod() {
		try {
			return Method.valueOf(method);
		} catch (Exception e) {
			throw new RestException(CommonCode.REQUEST_INVALID, "Invalid payment method.");
		}
	}

}
