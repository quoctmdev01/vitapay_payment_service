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

	@JsonProperty("result_code")
	private String resultCode;

	@JsonProperty("error_code")
	private String errorCode;

	@JsonProperty("error_description")
	private String errorDescription;
	
	@JsonProperty("refund_date")
	private String refundDate;
	
	@JsonProperty("refund_id")
	private Long refundId;
	
	@JsonProperty("refund_amount")
	private Long refundAmount;
	
	@JsonProperty("currency")
	private String currency;
	
	@JsonProperty("refund_type")
	private Integer refundType;
	
	@JsonProperty("description")
	private String description;
	
	@JsonProperty("reason")
	private String reason;
	
	@JsonProperty("status")
	private Integer status;

}
