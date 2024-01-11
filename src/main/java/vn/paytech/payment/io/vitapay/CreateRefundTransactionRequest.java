package vn.paytech.payment.io.vitapay;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

import org.springframework.util.StringUtils;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JConstants.TransactionRefundType;
import vn.paytech.payment.common.ValidationConstants.QrCodeVaRefundRequestValidation;
import vn.paytech.payment.exception.RestException;

@Data
@NoArgsConstructor
@AllArgsConstructor
	public class CreateRefundTransactionRequest {

	@NotBlank(message = "transactionId id không hợp lệ")
	private String transactionId;

	@NotNull(groups = QrCodeVaRefundRequestValidation.class, message = "requestUserId không hợp lệ")
	private Integer requestUserId;

	@NotBlank(groups = QrCodeVaRefundRequestValidation.class, message = "requestUserName không hợp lệ")
	private String requestUserName;

	private String accountId;

	private Long amount;

	private String type;

	private String refundType;

	private String description;

	/**
	 * Default value : REVERT
	 * 
	 * @return TransactionRefundType : loại refund
	 */
	public TransactionRefundType getTransactionRefundType() {
		try {
			return StringUtils.hasText(type) ? TransactionRefundType.valueOf(type) : TransactionRefundType.REVERT;
		} catch (Exception e) {
			throw new RestException(CommonCode.REQUEST_INVALID, "TransactionRefundType không hợp lệ.");
		}
	}

}
