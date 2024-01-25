package vn.paytech.payment.io.napas;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Data;

@Data
public class NapasOAuthResponse {

	@JsonProperty("access_token")
	private String accessToken;

	@JsonProperty("token_type")
	private String tokenType;

	@JsonProperty("refresh_token")
	private String refreshToken;

	@JsonProperty("expires_in")
	private long expiresIn;

	private String scope;

}
