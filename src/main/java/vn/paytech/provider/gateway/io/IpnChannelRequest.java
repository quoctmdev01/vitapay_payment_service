package vn.paytech.provider.gateway.io;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class IpnChannelRequest {
	String transactionId;
}
