package vn.paytech.payment.io.napas;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import vn.paytech.payment.io.payment.PaymentAuthorizeRequest;

@Getter
@Setter
@NoArgsConstructor
public class NapasAuthorizeCredential extends PaymentAuthorizeRequest {

	private String authorizationId;
	private int authorizationType;
	private int authorizationRouteId;
	
	private NapasAuthenticationScheme authenticationScheme;
	
	private String encryptedCardNumber;
	
	private String decryptedToken;
	
	private String cardDate;
	
}
