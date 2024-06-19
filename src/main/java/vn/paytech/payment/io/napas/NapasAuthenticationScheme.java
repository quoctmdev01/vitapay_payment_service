package vn.paytech.payment.io.napas;

public enum NapasAuthenticationScheme {

	PURCHASE_OTP("PURCHASE_OTP"), PURCHASE_WITH_RETURNED_TOKEN("PURCHASE_WITH_RETURNED_TOKEN"),
	PURCHASE_ACCOUNT("PURCHASE_ACCOUNT");

	private final String operation;

	private NapasAuthenticationScheme(String operation) {
		this.operation = operation;
	}

	public String getOperation() {
		return operation;
	}

}
