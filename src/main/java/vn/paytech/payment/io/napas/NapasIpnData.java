package vn.paytech.payment.io.napas;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import lombok.Data;

@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class NapasIpnData {

	private NapasTokenResult tokenResult;
	private NapasPaymentResult paymentResult;
	private String message;

}
