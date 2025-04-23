package vn.paytech.payment.core.handler.card.international.fptpay.connect.io.ipn;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FptPayRefundIpnRequest {

	@JsonProperty("result_code")
	private String resultCode;
	
	private String message;

	@JsonProperty("refund_date")
	private String refundDate;

	@JsonProperty("refund_id")
	private Long refundId;

	@JsonProperty("refund_amount")
	private Long refundAmount;

	private String currency;

	@JsonProperty("refund_type")
	private Integer refundType;

	private String description;

	@JsonProperty("order_id")
	private String orderId;

	private Integer status;
	
	private String signature;

}
