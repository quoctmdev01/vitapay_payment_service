package vn.paytech.payment.io;

import javax.validation.constraints.NotBlank;

import lombok.Data;

@Data
public class CreatePaymentByTokenRequest {

	@NotBlank(message = "Order Id không được để trống.")
	private String orderId;

	@NotBlank(message = "Token không được để trống.")
	private String token;

}
