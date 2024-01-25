package vn.paytech.payment.io.client.wallet;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RefundRecordRequest {

	@JsonProperty("request_id")
	private String requestId;
	
	@JsonProperty("transaction_id")
	private String transactionId;
	
	private long amount;
	
	private String checksum;
	
}
