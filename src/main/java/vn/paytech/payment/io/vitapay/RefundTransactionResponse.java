package vn.paytech.payment.io.vitapay;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RefundTransactionResponse {

	private String status;

	private String message;

	private Object data;

}
