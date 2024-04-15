package vn.paytech.payment.service.facade.payment.napas.connect.io;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class NapasCredential {
	private String clientId;
	private String clientSecret;
	private String username;
	private String password;
}
