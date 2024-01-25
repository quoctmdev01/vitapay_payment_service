package vn.paytech.payment.io.napas;

import lombok.Data;

@Data
public class NapasAuthorizationRequest {
	private String apiOperation;
	private NapasInputParameters inputParameters;
	private NapasOrder order;
	private NapasSourceOfFunds sourceOfFunds;
	private String channel;
	private NapasSubmerchant submerchant;
}
