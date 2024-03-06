package vn.paytech.payment.io.napas;

import javax.validation.constraints.NotBlank;

import lombok.Data;
import lombok.NoArgsConstructor;
import vn.paytech.payment.io.napas.NapasAuthorizeRequestValidationDefiner.NapasAuthorizeRequestCardValidation;
import vn.paytech.payment.io.napas.NapasAuthorizeRequestValidationDefiner.NapasAuthorizeRequestTokenValidation;

@Data
@NoArgsConstructor
public class NapasAuthorizeRequest {
	
	@NotBlank(message = "orderId không hợp lệ", groups = NapasAuthorizeRequestValidationDefiner.class)
	private String orderId;
	
	@NotBlank(message = "token không hợp lệ", groups = NapasAuthorizeRequestTokenValidation.class)
	private String token;
	
	@NotBlank(message = "bankCode không hợp lệ", groups = NapasAuthorizeRequestCardValidation.class)
	private String bankCode;

	@NotBlank(message = "atmCardHolder không hợp lệ", groups = NapasAuthorizeRequestCardValidation.class)
	private String atmCardHolder;

	@NotBlank(message = "atmCardNo không hợp lệ", groups = NapasAuthorizeRequestCardValidation.class)
	private String atmCardNo;

	private String atmExpireMonth;

	private String atmExpireYear;

	private String cvv;

	@NotBlank(message = "không hợp lệ", groups = NapasAuthorizeRequestValidationDefiner.class)
	private String ipAddress;
	
	private String deviceId;
	
	private String enviroment;
	
	private boolean saveCardInfo;

}
