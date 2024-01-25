package vn.paytech.payment.io.napas;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class NapasRefundResponse {

	private String apiOperation;
	private NapasAuthorizationResponse authorizationResponse;
	private String merchantId;
	private NapasOrder order;
	private NapasResponse response;
	private String result;
	private NapasSourceOfFunds sourceOfFunds;
	private String timeOfRecord;
	private NapasTransaction transaction;
	private String version;
	private String channel;

}
