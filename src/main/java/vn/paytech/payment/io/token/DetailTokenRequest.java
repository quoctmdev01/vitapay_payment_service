package vn.paytech.payment.io.token;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DetailTokenRequest {

	private String orderId;
	private String orderKey;
	private String channel;
	private String token;
	
}
