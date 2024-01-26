package vn.paytech.payment.service.facade.refund.valueobj;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TransactionAggregateProjection {

	private String status;
	private long count;
	
}
