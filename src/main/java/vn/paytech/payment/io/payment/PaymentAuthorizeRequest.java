package vn.paytech.payment.io.payment;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

import lombok.Data;
import lombok.NoArgsConstructor;
import vn.paytech.payment.io.napas.NapasAuthorizeRequestValidationDefiner;
import vn.paytech.payment.io.napas.NapasAuthorizeRequestValidationDefiner.NapasAuthorizeRequestAccountValidation;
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

	@NotBlank(message = "Thông tin tài khoản không hợp lệ, vui lòng kiểm tra và thử lại.", groups = { NapasAuthorizeRequestCardValidation.class, NapasAuthorizeRequestAccountValidation.class })
	private String bankCode;

	@NotBlank(message = "Tên chủ thẻ không hợp lệ", groups = NapasAuthorizeRequestCardValidation.class)
	private String atmCardHolder;

	@NotBlank(message = "Số thẻ không hợp lệ", groups = NapasAuthorizeRequestCardValidation.class)
	@Size(min = 6, message = "Số thẻ không hợp lệ", groups = NapasAuthorizeRequestCardValidation.class)
	private String atmCardNo;

	private String atmExpireMonth;

	private String atmExpireYear;

	private String cvv;

	@NotBlank(message = "Thông tin tài khoản không hợp lệ, vui lòng kiểm tra và thử lại.", groups = NapasAuthorizeRequestAccountValidation.class)
	@Pattern(regexp = "[a-zA-Z0-9]+", message = "Thông tin tài khoản không hợp lệ, vui lòng kiểm tra và thử lại.", groups = NapasAuthorizeRequestAccountValidation.class)
	private String accountNumber;

	@NotBlank(message = "Thông tin tài khoản không hợp lệ, vui lòng kiểm tra và thử lại.", groups = NapasAuthorizeRequestAccountValidation.class)
	private String accountName;
	
	private String accountPhone;
	
	private String accountIdentity;

	private String accountIbUsername;

	private String accountEmail;

	private String accountTaxCode;

	private String accountHardToken;

	private String accountCustomerCode;

	@NotBlank(message = "không hợp lệ", groups = NapasAuthorizeRequestValidationDefiner.class)
	private String ipAddress;

	private String deviceId;

	private String enviroment;

	private boolean saveCardInfo;
	
	private String type;

}
