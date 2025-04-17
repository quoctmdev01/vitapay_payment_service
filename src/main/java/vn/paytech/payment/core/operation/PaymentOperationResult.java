package vn.paytech.payment.core.operation;

public enum PaymentOperationResult {

	/**
	 * Thành công và xử lý gd
	 */
	SUCCEEDED,

	/**
	 * Thành công và không xử lý gd mà chờ ipn
	 */
	APPROVED,

	FAILED, PENDING, INOPERATIVE, RISK, INVALID, REQUIRES_ACTION

}
