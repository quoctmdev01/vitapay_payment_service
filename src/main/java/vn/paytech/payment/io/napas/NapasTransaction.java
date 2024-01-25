package vn.paytech.payment.io.napas;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;

import lombok.Data;

@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class NapasTransaction {

	@JsonInclude(Include.NON_NULL)
	private NapasAcquirer acquirer;
	
	private Long amount;
	
	private String currency;
	
	@JsonInclude(Include.NON_NULL)
	private String id;
	
	@JsonInclude(Include.NON_NULL)
	private String type;
	
}
