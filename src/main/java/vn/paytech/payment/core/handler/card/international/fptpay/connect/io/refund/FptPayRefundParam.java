package vn.paytech.payment.core.handler.card.international.fptpay.connect.io.refund;

import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class FptPayRefundParam {

	private String id;
	private String paymentId;
	private Long amount;
	private boolean total;
	private String description;

}
