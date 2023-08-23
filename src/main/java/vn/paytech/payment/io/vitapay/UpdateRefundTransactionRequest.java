package vn.paytech.payment.io.vitapay;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JConstants.TransactionRefundType;
import vn.paytech.payment.exception.RestException;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateRefundTransactionRequest {

	private String type;

	private String description;

	public TransactionRefundType getTransactionRefundType() {
		try {
			return TransactionRefundType.valueOf(type);
		} catch (Exception e) {
			throw new RestException(CommonCode.REQUEST_INVALID, "TransactionRefundType không hợp lệ.");
		}
	}

}
