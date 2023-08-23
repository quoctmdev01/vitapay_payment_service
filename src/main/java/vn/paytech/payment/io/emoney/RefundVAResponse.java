package vn.paytech.payment.io.emoney;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RefundVAResponse extends BaseResponse {

	private String requestId;
	private String hostTime;

	private Partner partner;
	private Account account;

	private RevertDeposit reverseDeposit;
	
}
