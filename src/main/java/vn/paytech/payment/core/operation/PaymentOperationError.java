package vn.paytech.payment.core.operation;

import lombok.Builder;
import lombok.Data;
import vn.paytech.payment.common.ServiceResponseCode;

@Data
@Builder
public class PaymentOperationError {

	private ServiceResponseCode code;
	private String param;
	private String message;

}
