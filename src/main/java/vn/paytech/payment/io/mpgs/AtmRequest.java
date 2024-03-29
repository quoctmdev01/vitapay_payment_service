package vn.paytech.payment.io.mpgs;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AtmRequest {

	private String orderId;

	private String sessionId;

	private String bankCode;

	private String atmCardHolder;

	private String atmCardNo;

	private String atmExpireMonth;

	private String atmExpireYear;

	private String cvv;

	private boolean saveCardInfo;

	private boolean linkNapas = false;

	private String ipAddress;

	public String toString() {
		return "[bankCode=" + this.bankCode + "],[orderId=" + this.orderId + "] [atmCardHolder=" + this.atmCardHolder
				+ "]";
	}

	public AtmRequest() {
	}

	public AtmRequest(String orderId) {
		this.orderId = orderId;
	}
}
