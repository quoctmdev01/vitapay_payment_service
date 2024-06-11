package vn.paytech.payment.io.payment;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

import lombok.Data;
import lombok.NoArgsConstructor;
import vn.paytech.payment.io.napas.NapasAuthorizeRequestValidationDefiner;
import vn.paytech.payment.io.napas.NapasAuthorizeRequestValidationDefiner.NapasAuthorizeRequestCardValidation;
import vn.paytech.payment.io.napas.NapasAuthorizeRequestValidationDefiner.NapasAuthorizeRequestTokenValidation;

@Data
@NoArgsConstructor
public class PaymentAuthorizeRequest {

	@NotBlank(message = "Mã đơn hàng không hợp lệ", groups = NapasAuthorizeRequestValidationDefiner.class)
	private String orderId;

	private String orderKey;

	@NotBlank(message = "Token không hợp lệ", groups = NapasAuthorizeRequestTokenValidation.class)
	private String token;

	private String sessionId;

	@NotBlank(message = "bankCode không hợp lệ", groups = NapasAuthorizeRequestCardValidation.class)
	private String bankCode;

	@NotBlank(message = "Tên chủ thẻ không hợp lệ", groups = NapasAuthorizeRequestCardValidation.class)
	private String atmCardHolder;

	@NotBlank(message = "Số thẻ không hợp lệ", groups = NapasAuthorizeRequestCardValidation.class)
	@Size(min = 6, message = "Số thẻ không hợp lệ", groups = NapasAuthorizeRequestCardValidation.class)
	private String atmCardNo;

	private String atmExpireMonth;

	private String atmExpireYear;

	private String cvv;

	@NotBlank(message = "không hợp lệ", groups = NapasAuthorizeRequestValidationDefiner.class)
	private String ipAddress;

	private String deviceId;

	private String enviroment;

	private boolean saveCardInfo;
	
	private String type;

}
