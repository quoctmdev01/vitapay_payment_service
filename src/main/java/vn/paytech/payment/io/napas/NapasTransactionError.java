package vn.paytech.payment.io.napas;

import lombok.Data;

@Data
public class NapasTransactionError {
	private String cause;
	private String explanation;
	private String validationType;
	private String supportCode;
}
