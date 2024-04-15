package vn.paytech.payment.io.mpgs;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonInclude(Include.NON_NULL)
public class AuthorizeResponseDto {
	
	String cardSecurityCodeError;
	String commercialCardIndicator;
	String date;
	String financialNetworkCode;
	String financialNetworkDate;
	String posData;
	String posEntryMode;
	String processingCode;
	String responseCode;
	String stan;
	String time;
	String transactionIdentifier;
	String commercialCard;
	
}
