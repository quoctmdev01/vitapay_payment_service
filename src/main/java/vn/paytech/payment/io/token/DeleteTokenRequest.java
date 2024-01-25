package vn.paytech.payment.io.token;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import vn.paytech.payment.common.JConstants.TokenType;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DeleteTokenRequest {

	@NotBlank(message = "token không hợp lệ.")
	private String token;
	
	@NotNull(message = "tokenType không hợp lệ.")
	private TokenType tokenType;
	
}
