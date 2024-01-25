package vn.paytech.payment.io.napas;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import lombok.Data;

@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class NapasPaymentResult {

	private String apiOperation;
	private String merchantId;
	private NapasOrder order;
	private NapasResponse response;
	private String result;
	private NapasSourceOfFunds sourceOfFunds;
	private NapasTransaction transaction;
	private NapasError error;
	private String version;
	private String channel;

}
