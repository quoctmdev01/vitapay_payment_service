package vn.paytech.payment.service.facade.payment.zalopay.connect.io;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ZaloPayRetrieveResponse {

	@JsonProperty("return_code")
	private int returnCode;

	@JsonProperty("return_message")
	private String returnMessage;

	@JsonProperty("sub_return_code")
	private int subReturnCode;

	@JsonProperty("sub_return_message")
	private String subReturnMessage;

	@JsonProperty("is_processing")
	private boolean isProcessing;

	private long amount;

	@JsonProperty("discount_amount")
	private long discountAmount;

	@JsonProperty("zp_trans_id")
	private long zpTransId;

}
