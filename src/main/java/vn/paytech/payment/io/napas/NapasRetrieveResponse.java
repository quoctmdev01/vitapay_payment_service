package vn.paytech.payment.io.napas;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class NapasRetrieveResponse {

	private String apiOperation;
	private NapasOrder order;
	private NapasResponse response;
	private String result;
	private NapasSourceOfFunds sourceOfFunds;
	private NapasTransaction transaction;
	private String version;
	private NapasError error;
	
}
