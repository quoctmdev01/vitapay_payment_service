package vn.paytech.payment.core.handler.card.international.fptpay.connect.io.refund;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class FptPayRetrieveRefundRequest {

	@JsonProperty("merchant_id")
	private String merchantId;

	@JsonProperty("terminal_id")
	private String terminalId;

	@JsonProperty("order_id")
	private String orderId;
	
	@JsonProperty("trace_id")
	private String traceId;
	
	@JsonProperty("refund_id")
	private Long refundId;
	
	@JsonProperty("signature")
	private String signature;

}
