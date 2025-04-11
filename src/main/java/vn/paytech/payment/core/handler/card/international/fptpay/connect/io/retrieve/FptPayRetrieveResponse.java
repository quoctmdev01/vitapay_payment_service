package vn.paytech.payment.core.handler.card.international.fptpay.connect.io.retrieve;

import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.common.FptPayOrder;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.common.FptPayPayment;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.common.FptPayResult;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.common.FptPayToken;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.common.FptPayTxn;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class FptPayRetrieveResponse {

	private FptPayTxn txn;
	private FptPayOrder order;
	private FptPayResult result;
	private FptPayPayment payment;
	private FptPayToken token;
	
}
