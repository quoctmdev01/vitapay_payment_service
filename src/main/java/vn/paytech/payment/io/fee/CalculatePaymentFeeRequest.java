package vn.paytech.payment.io.fee;

import lombok.NoArgsConstructor;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JConstants.Method;
import vn.paytech.payment.exception.RestException;

import javax.validation.constraints.NotBlank;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;

import lombok.Data;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CalculatePaymentFeeRequest {

	@NotBlank(message = "OrderId is required.")
	private String orderId;

	@NotBlank(message = "Method is required.")
	private String method;
	
	private String orderKey;
	
	@JsonProperty("promotions")
	private String[] promotionCodes;

	public Method getPaymentMethod() {
		try {
			return Method.valueOf(method);
		} catch (Exception e) {
			throw new RestException(CommonCode.REQUEST_INVALID, "Invalid payment method.");
		}
	}

}
