package vn.paytech.payment.io.napas;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;

import com.sun.istack.NotNull;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class NapasIpnRequest {

	@NotBlank
	private String paymentId;
	
	@NotBlank
	private String correlationId;

	@NotBlank
	private String channel;

	@NotBlank
	private String authenticationScheme;
	
	@NotBlank
	private String signature;

	@Valid
	@NotNull
	private NapasIpnResult napasResult;

}
