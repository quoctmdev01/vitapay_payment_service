package vn.paytech.payment.io.ipn;

import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import vn.paytech.payment.io.token.SavedTokenVO;

@Builder
@Data
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class IpnRequest {

	private String transactionId;
	private String orderId;
	private String billId;
	private String refId;
	private Long amount;
	private Long fee;
	private String method;
	private String moreInfo;
	private String paymentDateTime;
	private String bankCode;
	private String status;
	private String message;
	private IpnSourceOfFunds sourceOfFunds;
	private SavedTokenVO token;

}
