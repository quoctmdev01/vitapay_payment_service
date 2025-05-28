package vn.paytech.payment.core.operation.data;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import vn.paytech.payment.entity.CardToken;
import vn.paytech.payment.entity.Payment;

@Data
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentOperationData {

	protected Payment payment;
	protected CardToken token;
	
	
}
