package vn.paytech.provider.gateway.io.emoney;

import lombok.Getter;
import lombok.Setter;
import javax.validation.constraints.Email;
import javax.validation.constraints.Pattern;

@Getter
@Setter
public class QRCodeRequest {
	String orderId;
	
	String fullName;
	
	@Pattern(regexp = "\\d{10}", message = "Số điện thoại không hợp lệ")
	String phone;
	
	@Email(message = "Địa chỉ email không hợp lệ")
	String email;
	
	String idNo;
	
	String bankCode;
}
