package vn.paytech.payment.service.facade.payment.zalopay.execute.io;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ZaloPayIpnResponse {

	@JsonProperty("return_code")
	private String returnCode;

	@JsonProperty("return_message")
	private String returnMessage;
	
}
