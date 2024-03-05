package vn.paytech.payment.io.napas;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class NapasAuthorizeCredential extends NapasAuthorizeRequest {

	private String authorizationId;
	private int authorizationType;
	private int authorizationRouteId;
	
	private NapasAuthenticationScheme authenticationScheme;
	
	private String encryptedCardNumber;
	
	private String decryptedToken;
	
	private String cardDate;
	
}
