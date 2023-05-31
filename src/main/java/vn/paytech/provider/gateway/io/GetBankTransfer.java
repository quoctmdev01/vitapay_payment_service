package vn.paytech.provider.gateway.io;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class GetBankTransfer {
	String channel;
	String orderId;
}
