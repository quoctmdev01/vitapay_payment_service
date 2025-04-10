package vn.paytech.payment.core.handler.card.international.fptpay.connect.io.ipn;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.init_payment.common.FptPayOrder;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.init_payment.common.FptPayPayment;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.init_payment.common.FptPayResult;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.init_payment.common.FptPayToken;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.init_payment.common.FptPayTxn;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FptPayIpnRequest {

	@JsonProperty("merchant_id")
	private String merchantId;

	@JsonProperty("terminal_id")
	private String terminalId;

	private FptPayTxn txn;
	private FptPayOrder order;
	private FptPayPayment payment;
	private FptPayToken token;
	private FptPayResult result;

	private String signature;

}
