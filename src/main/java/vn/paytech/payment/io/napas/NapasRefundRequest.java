package vn.paytech.payment.io.napas;

import lombok.Data;

@Data
public class NapasRefundRequest {
	private String apiOperation;
	private NapasTransaction transaction;
	private String channel;
}
