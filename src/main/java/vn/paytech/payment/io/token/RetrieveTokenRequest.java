package vn.paytech.payment.io.token;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import vn.paytech.payment.common.JConstants.TokenType;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RetrieveTokenRequest {

	@NotBlank(message = "payerId không hợp lệ.")
	private String payerId;
	
	private String providerCode;
	
	@NotNull(message = "tokenType không hợp lệ.")
	private TokenType tokenType;
	
}
