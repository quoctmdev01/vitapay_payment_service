package vn.paytech.payment.io.ipn;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Data;

@Data
public class IpnRequest {

	@JsonProperty("merchant_code")
	private String merchantCode;

	@JsonProperty("transction_id")
	private String transctionId;

	@JsonProperty("order_id")
	private String orderId;

	private String amount;

	@JsonProperty("bill_id")
	private String billId;

	@JsonProperty("ref_id")
	private String refId;

	@JsonProperty("transaction_datetime")
	private String transactionDatetime;

	@JsonProperty("error_code")
	private String errorCode;

	@JsonProperty("error_message")
	private String errorMessage;

}
