package vn.paytech.payment.io.napas;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class NapasRetrieveTokenResponse {
	private String status;
	private String merchantId;
	private String result;
	private String token;
	private String domestic;
	private String orderId;
}
