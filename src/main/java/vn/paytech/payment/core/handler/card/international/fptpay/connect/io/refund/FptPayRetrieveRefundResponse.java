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
public class FptPayRetrieveRefundResponse {

	@JsonProperty("merchant_id")
	private String merchantId;

	@JsonProperty("terminal_id")
	private String terminalId;

	@JsonProperty("order_id")
	private String orderId;
	
	@JsonProperty("trace_id")
	private String traceId;
	
	@JsonProperty("refund_amount")
	private Long refundAmount;
	
	@JsonProperty("currency")
	private String currency;
	
	@JsonProperty("refund_type")
	private Integer refundType;
	
	@JsonProperty("description")
	private String description;
	
	@JsonProperty("signature")
	private String signature;

}
