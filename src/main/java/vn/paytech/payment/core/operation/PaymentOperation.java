package vn.paytech.payment.core.operation;

import lombok.Builder;
import lombok.Data;
import vn.paytech.payment.core.operation.action.NextAction;
import vn.paytech.payment.core.operation.inoperative.InoperativeType;

/**
 * Kết quả thực hiện hành động
 */
@Data
@Builder
public class PaymentOperation<T> {

	private PaymentOperationResult result;
	private NextAction nextAction;
	private InoperativeType inoperativeType;
	private T data;
	private Long retryableTime;
	private String description;
	private RuntimeException error;

}
