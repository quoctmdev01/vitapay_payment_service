package vn.paytech.payment.core.operation.inoperative;

public enum InoperativeType {

	AMOUNT_INVALID("Giao dịch sai số tiền"), DUPLICATE_PAYMENT("Thanh toán nhiều lần"), INVALID("Giao dịch không hợp lệ");

	private final String description;

	private InoperativeType(String description) {
		this.description = description;
	}

	public String getDescription() {
		return description;
	}
	
}
