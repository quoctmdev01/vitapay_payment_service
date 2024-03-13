package vn.paytech.payment.io.mpgs;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TokenDto {

	private String token;

	private String type;

	public TokenDto(String token) {
		this.token = token;
	}

}
