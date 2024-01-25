package vn.paytech.payment.io.napas;

import lombok.Data;

@Data
public class NapasGetDataKeyResponse {
	private String apiOperation;
	private String merchantId;
	private NapasOrder order;
	private NapasResponse response;
	private String result;
	private String dataKey;
	private String napasKey;
	private NapasTransactionError error;
	private NapasTransaction transaction;
	private String version;
	private String channel;
}
