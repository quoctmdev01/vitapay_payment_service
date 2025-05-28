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
public class FptPayGetAccessTokenResponse {

	@JsonProperty("access_token")
	private String access_token;

	@JsonProperty("expires_in")
	private Long expiresIn;
	
	@JsonProperty("error")
	private String error;
	
	@JsonProperty("error_description")
	private String errorDescription;
	
}
