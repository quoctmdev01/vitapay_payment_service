package vn.paytech.payment.outbox.refund;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RetrieveRefundOutboxData {

	private String id;
	
}
