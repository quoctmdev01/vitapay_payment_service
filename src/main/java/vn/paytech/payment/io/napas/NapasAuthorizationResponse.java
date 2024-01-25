package vn.paytech.payment.io.napas;

import lombok.Data;

@Data
public class NapasAuthorizationResponse {

	private String commercialCardIndicator;
	private String date;
	private String financialNetworkDate;
	private String processingCode;
	private String responseCode;
	private String stan;
	private String time;
	private String transactionIdentifier;

}
