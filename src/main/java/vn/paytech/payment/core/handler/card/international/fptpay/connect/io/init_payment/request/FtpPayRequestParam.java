package vn.paytech.payment.core.handler.card.international.fptpay.connect.io.init_payment.request;

import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import vn.paytech.payment.core.payment_method.Card;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class FtpPayRequestParam {

	private String id;
	private long amount;
	private Card card;
	private String token;
	private boolean returnToken;
	private boolean autoPay;
	private int paymentMethodOption;
	
}
