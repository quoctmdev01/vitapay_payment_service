package vn.paytech.payment.io;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class GetBankTransfer {
	String channel;
	String orderId;
}
