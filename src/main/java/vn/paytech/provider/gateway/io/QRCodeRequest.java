package vn.paytech.provider.gateway.io;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class QRCodeRequest {
	String orderId;
	String phone;
	String email;
	String identity;
	String bankCode;
}
