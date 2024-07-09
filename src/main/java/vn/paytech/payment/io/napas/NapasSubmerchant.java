package vn.paytech.payment.io.napas;

import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.Data;

@Data
public class NapasSubmerchant {
	
	@JsonInclude(JsonInclude.Include.NON_NULL)
	private String code;
	
	@JsonInclude(JsonInclude.Include.NON_NULL)
	private String name;
	
	@JsonInclude(JsonInclude.Include.NON_NULL)
	private String referenceId;
	
}
