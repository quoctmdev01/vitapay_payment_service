package vn.paytech.payment.io.vitapay;

import javax.validation.constraints.NotBlank;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExecuteRefundTransactionRequest {

	@NotBlank(message = "requestId không hợp lệ")
	private String requestId;
	
	private String transactionId;
	
	@NotBlank(message = "status không hợp lệ")
	private String status;
	
	private String message;
	
	private String reason;

}
