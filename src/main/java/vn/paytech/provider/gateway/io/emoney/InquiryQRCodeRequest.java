package vn.paytech.provider.gateway.io.emoney;

import lombok.Getter;
import lombok.Setter;
import vn.paytech.provider.gateway.common.JConstants.Regex;

import javax.validation.constraints.Email;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

@Getter
@Setter
public class InquiryQRCodeRequest {
	String transactionId;
}
