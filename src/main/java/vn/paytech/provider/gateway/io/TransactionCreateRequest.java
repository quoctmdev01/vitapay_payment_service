package vn.paytech.provider.gateway.io;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;

import com.fasterxml.jackson.annotation.JsonCreator;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import vn.paytech.provider.gateway.common.JConstants.TransactionStatus;

@Getter
@Setter
@Data
public class TransactionCreateRequest {
	private String id;
	private String refId;
	private Long fromUserId;
	private Long toUserId;
	private Long amount;
	private Long fee;
	private String feeType;
	private String transferType;
	protected String bankCode;
	protected String verifyCode;
	private String content;
	private String status;
	private String type;
	private String method;
	private String channel;
	private String signature;
	private String parentId;

	public TransactionCreateRequest(String orderId, String bankCode, String channel, Long fromUser, Long toUser, Long amount, Long fee, String feeType, String transferType, TransactionStatus status, String method, String type, String parentId) {
		this.fromUserId = fromUser;
		this.toUserId = toUser;
		this.amount = amount;
		this.fee = fee;
		this.bankCode = bankCode;
		this.status = status.name();
		this.refId = orderId;
		this.type= type;
		this.feeType = feeType;
		this.transferType = transferType;
		this.method = method;
		this.channel = channel;
		this.parentId = parentId;
	}
	
	
	public String generateSignature() {
		StringBuilder sb = new StringBuilder();
	    try {
	        sb.append(URLEncoder.encode("fromUserId", "UTF-8")).append("=").append(fromUserId);
	        sb.append("&").append(URLEncoder.encode("toUserId", "UTF-8")).append("=").append(toUserId);
	        sb.append("&").append(URLEncoder.encode("amount", "UTF-8")).append("=").append(amount);
	        sb.append("&").append(URLEncoder.encode("fee", "UTF-8")).append("=").append(fee);
	        sb.append("&").append(URLEncoder.encode("bankCode", "UTF-8")).append("=").append(URLEncoder.encode(bankCode, "UTF-8"));
	        sb.append("&").append(URLEncoder.encode("status", "UTF-8")).append("=").append(URLEncoder.encode(status, "UTF-8"));
	    } catch (UnsupportedEncodingException e) {
	    	e.printStackTrace();
	        return null;
	    }
	    return sb.toString();
	}
	
}
