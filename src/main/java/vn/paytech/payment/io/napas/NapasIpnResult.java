package vn.paytech.payment.io.napas;

import javax.validation.constraints.NotBlank;

import lombok.Data;

@Data
public class NapasIpnResult {

	@NotBlank
	private String data;
	
	@NotBlank
	private String checksum;
	
	private String submit;

}
