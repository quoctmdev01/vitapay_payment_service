package vn.paytech.payment.io.emoney;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class QRCodeVAIPNRequest {

	private String channel;
	private String requestId;
	private String accountId;
	private String partnerId;
	private String requestTime;
	private String mappingId;
	private String accountNumber;
	private String accountName;
	private String issuerId;
	private String issuerName;
	private String type;
	private Long amount;
	private String transactionId;
	private String resourceId;
	private String refer;
	private String status;
	private String receiveTime;
	private String checksum;

}
