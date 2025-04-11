package vn.paytech.payment.core.handler.card.international.fptpay.connect.io.ipn;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.common.FptPayOrder;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.common.FptPayPayment;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.common.FptPayResult;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.common.FptPayToken;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.common.FptPayTxn;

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
