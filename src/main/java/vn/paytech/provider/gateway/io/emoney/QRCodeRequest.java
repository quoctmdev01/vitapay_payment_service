package vn.paytech.provider.gateway.io.emoney;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class QRCodeRequest {
	String orderId;
	String fullName;
	String phone;
	String email;
	String idNo;
	String bankCode;
}
