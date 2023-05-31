package vn.paytech.provider.gateway.io.emoney;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class QRCodeVAIPNRequest {
	String mappingId;
	String accountNumber;
	String accountName;
	String issuerId;
	String issuerName;
	String type;
	String transactionId;
	Long amount;
	String receiveTime;
//	String status;
	
	public QRCodeVAIPNRequest() {
		
	}

	public QRCodeVAIPNRequest(String mappingId, String accountNumber, String accountName, String issuerId,
			String issuerName, String type, Long amount, String transactionId, String receiveTime) {
		this.mappingId = mappingId;
		this.accountName = accountName;
		this.accountNumber = accountNumber;
		this.issuerId = issuerId;
		this.issuerName = issuerName;
		this.type = type;
		this.amount = amount;
		this.transactionId = transactionId;
		this.receiveTime = receiveTime;
	}
}
