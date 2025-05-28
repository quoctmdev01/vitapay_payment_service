package vn.paytech.payment.core.io;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderRequest {

	private String customerId;
	private String customerName;
	private String customerEmail;
	private String customerPhone;
	private Long amount;
	private String billId;
	private String refId;
	private String paymentMethod;
	private String callBackUrl;
	private String memo;
	
	private String token;
	private String tokenType;

}
