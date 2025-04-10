package vn.paytech.payment.core.handler.card.international.fptpay.connect.io.retrieve;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FptPayRetrieveRequest {

	@JsonProperty("merchant_id")
	private String merchantId;

	@JsonProperty("terminal_id")
	private String terminalId;

	@JsonProperty("order_id")
	private String orderId;

	@JsonProperty("signature")
	private String signature;

}
