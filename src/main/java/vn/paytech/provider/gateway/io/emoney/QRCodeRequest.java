package vn.paytech.provider.gateway.io.emoney;

import lombok.Getter;
import lombok.Setter;
import vn.paytech.provider.gateway.common.JConstants.Regex;

import javax.validation.constraints.Email;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

@Getter
@Setter
public class QRCodeRequest {
	String orderId;
	
//	@Pattern(regexp = "[^(\\'\\\"@#%^&*=)+{<?>}]{1,}", message = "Họ và tên không hợp lệ")
	@Size(min = 2, max = 100, message = "Họ và tên phải có từ 2 đến 100 ký tự")
    @Pattern(regexp = "[^('\"@#%^&*=)+{<?>}]{1,}", message = "Họ và Tên không hợp lệ. Vui lòng kiểm tra lại!")
	String fullName;
	
	@Pattern(regexp = "^[0-9]{0,11}$", message = "Số điện thoại không hợp lệ")
	String phone;
	
	@Size(min = 2, max = 100, message = "Email phải có từ 2 đến 100 ký tự")
	@Email(message = "Địa chỉ email không hợp lệ")
	String email;
	
	String idNo;
	
	String bankCode;
}
