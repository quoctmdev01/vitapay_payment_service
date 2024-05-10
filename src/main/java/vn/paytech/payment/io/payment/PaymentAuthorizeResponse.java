package vn.paytech.payment.io.payment;

import java.io.Serializable;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PaymentAuthorizeResponse implements Serializable {
	private String id;
	private String redirectUrl;
	private String redirectHtml;
	private String bankCode;
	private String status;
	private Long amount = 0L;
	private String authType;
	private String method;
	private Long fee = 0L;
	private Long discount = 0L;
	private int isDvc;
	private int dataValidationFail;
	private String returnUrl;
	private boolean requireOTP;
	private String content;
}
