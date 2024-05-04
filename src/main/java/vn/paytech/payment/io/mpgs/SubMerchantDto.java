package vn.paytech.payment.io.mpgs;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonInclude(Include.NON_DEFAULT)
public class SubMerchantDto {
	String identifier;
	String registeredName;
	String tradingName;
	AddressDto address;
	String email;
	String phone;
	String bankIndustryCode;
}
