package vn.paytech.payment.io.mpgs;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(Include.NON_NULL)
public class AuthenticationDto {
	@JsonProperty("3ds")
	D3sDto d3s;
	@JsonProperty("3ds1")
	D3s1Dto d3s1;
	@JsonProperty("3ds2")
	D3s2Dto d3s2;
	String payerInteraction;
	String acceptVersions;
	String channel;
	String purpose;
	RedirectDto redirect;
	String redirectHtml;
	String version;
	String redirectResponseUrl;
	String transactionId;
}
