package vn.paytech.payment.io.napas;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.Data;

@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class NapasSourceOfFunds {
	
	private String type;

	@JsonInclude(JsonInclude.Include.NON_NULL)
	private String token;
	
	private NapasProvider provided;
	
}
