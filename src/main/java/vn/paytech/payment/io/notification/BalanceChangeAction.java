package vn.paytech.payment.io.notification;

public enum BalanceChangeAction {
	
	PAYMENT_FROM_USER("Thanh toán hóa đơn"), PAYMENT_TO_MERCHANT("Lệnh thanh toán"), TRANSFER_FROM_USER("Chuyển tiền"),
	TRANSFER_TO_USER("Nhận tiền"), TOPUP_FROM_USER("Nạp tiền điện thoại"), TOPUP_TO_PROVIDER("Yên cầu nạp tiền"),
	DEPOSIT_FROM_USER("Nạp tiền vào ví"), DEPOSIT_TO_BANK("Yêu cầu nạp tiền"), WITHDRAW_FROM_USER("Rút tiền"),
	WITHDRAW_TO_BANK("Yêu cầ rút tiền"), UNDEFINED("UNDEFINED");

	public final String value;

	BalanceChangeAction(String value) {
		this.value = value;
	}
	
}