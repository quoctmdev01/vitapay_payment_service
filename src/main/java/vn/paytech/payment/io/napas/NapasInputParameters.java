package vn.paytech.payment.io.napas;

import lombok.Data;

@Data
public class NapasInputParameters {
	private String clientIP;
	private String deviceId;
	private String environment;
	private String cardScheme;
	private String enable3DSecure;
}
