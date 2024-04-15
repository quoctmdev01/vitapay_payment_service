package vn.paytech.payment.io.mpgs;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonInclude(Include.NON_NULL)
public class CardDto2 {
	String brand;
	String expiry;
	String fundingMethod;
	String issuer;
	String number;
	String scheme;
	String nameOnCard;
	String storedOnFile;
}
