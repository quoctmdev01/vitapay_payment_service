package vn.paytech.payment.io.vitapay;

import javax.validation.constraints.NotBlank;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ConfirmRefundTransactionRequest {

	@NotBlank(message = "requestId trống")
	private String requestId;

}
