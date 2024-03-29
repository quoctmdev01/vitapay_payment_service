package vn.paytech.payment.io.mpgs;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonInclude(Include.NON_NULL)
public class CardDto {
	
	private String brand;
	private ExpiryDto expiry;
	private String fundingMethod;
	private String issuer;
	private String number;
	private String scheme;
	private String nameOnCard;
	private String storedOnFile;
	private String securityCode;
	
}
