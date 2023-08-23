package vn.paytech.payment.io.vitapay;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RefundTransactionRequest {

	private String id;

	private String note;

}
