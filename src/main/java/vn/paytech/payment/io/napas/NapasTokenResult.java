package vn.paytech.payment.io.napas;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import lombok.Data;

@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class NapasTokenResult {

	private String result;
	private NapasResponse response;
	private String token;
	private NapasCard card;
	private String deviceId;
	private String orderId;

}
