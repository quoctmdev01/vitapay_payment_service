package vn.paytech.payment.service.facade.refund.valueobj;

import javax.validation.constraints.NotBlank;

import org.springframework.util.StringUtils;

import com.fasterxml.jackson.annotation.JsonIgnore;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JConstants.TransactionRefundScope;
import vn.paytech.payment.common.JConstants.TransactionRefundType;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.service.facade.refund.valueobj.RefundRequestValidationDefiner.ExecuteRefundRequestValidationDefiner;
import vn.paytech.payment.service.facade.refund.valueobj.RefundRequestValidationDefiner.RetrieveRefundRequestValidationDefiner;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RefundRequest {

	@NotBlank(message = "requestId is required.", groups = ExecuteRefundRequestValidationDefiner.class)
	@NotBlank(message = "requestId is required.", groups = RetrieveRefundRequestValidationDefiner.class)
	private String requestId;

	@NotBlank(message = "transactionId is required.", groups = ExecuteRefundRequestValidationDefiner.class)
	private String transactionId;

	private Long amount;

	private String type;

	private TransactionRefundScope refundScope;

	private Integer requestUserId;

	private String requestUserName;

	private String accountNumber;

	private String note;

	public RefundRequest(String requestId) {
		this.requestId = requestId;
	}

	/**
	 * Default value : REVERT
	 * 
	 * @return TransactionRefundType : loại refund
	 */
	@JsonIgnore
	public TransactionRefundType getTransactionRefundType() {
		try {
			return StringUtils.hasText(type) ? TransactionRefundType.valueOf(type) : TransactionRefundType.REVERT;
		} catch (Exception e) {
			throw new RestException(CommonCode.REQUEST_INVALID, "TransactionRefundType không hợp lệ.");
		}
	}

}
