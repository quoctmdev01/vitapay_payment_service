package vn.paytech.payment.io.ipn;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class IpnCard {
	private String nameOnCard;
	private String cardNumber;
	private String cardBrand;
	private String cardScheme;
	private String cardFundingMethod;
}
