package vn.paytech.payment.common;

public class ValidationConstants {

	public interface TransactionRefundRequestValidation {
	}

	public interface QrCodeVaRefundRequestValidation extends TransactionRefundRequestValidation {
	}

	public interface MpgsRefundRequestValidation extends TransactionRefundRequestValidation {
	}

}
