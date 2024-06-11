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
public class ZaloPayRetrieveRefundResponse {

	@JsonProperty("return_code")
	private int returnCode;

	@JsonProperty("return_message")
	private String returnMessage;

	@JsonProperty("sub_return_code")
	private int subReturnCode;

	@JsonProperty("sub_return_message")
	private String subReturnMessage;

}
