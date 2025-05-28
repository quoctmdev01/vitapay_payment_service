package vn.paytech.payment.io.attempt;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import vn.paytech.payment.core.operation.action.NextAction;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentAttemptResponse {

	private String id;
	
	private Long amount;
	
	@JsonProperty("next_action")
	private NextAction nextAction;

}
