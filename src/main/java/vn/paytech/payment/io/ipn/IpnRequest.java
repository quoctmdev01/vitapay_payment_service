package vn.paytech.payment.io.ipn;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import vn.paytech.payment.io.token.SavedTokenVO;

@Builder
@Data
@AllArgsConstructor
@NoArgsConstructor
public class IpnRequest {

	private String transactionId;
	private String orderId;
	private String billId;
	private String refId;
	private long amount;
	private String moreInfo;
	private String paymentDateTime;
	private String method;
	private String bankCode;
	private String bankAccountName;
	private String cardNumber;
	private String cardBrand;
	private String cardScheme;
	private String cardFundingMethod;
	private String status;
	private String message;
	
	@JsonInclude(Include.NON_NULL)
	private SavedTokenVO token;
	
}
