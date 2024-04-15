package vn.paytech.payment.io.mpgs;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonInclude(Include.NON_DEFAULT)
public class TransactionDto {
	
	String targetTransactionId;
	AquirerDto acquirer;
	long amount;
	String authenticationStatus;
	String currency;
	String id;
	String type;
	String reference;
	String authorizationCode;
	String receipt;
	String source;
	String stan;
	String terminal;
}
