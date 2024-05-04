package vn.paytech.payment.io.mpgs;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(Include.NON_NULL)
public class AuthenticatePayerRequestDto {

	private AuthenticationDto authentication;
	private String correlationId;
	private DeviceDto device;
	private OrderDto order;
	private SessionDto session;
	private TokenDto sourceOfFunds;
	private String apiOperation;

}
