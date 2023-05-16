package vn.paytech.provider.gateway.io;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;

import com.fasterxml.jackson.annotation.JsonCreator;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import vn.paytech.provider.gateway.common.JConstants.TransactionStatus;

@Getter
@Setter
@Data
public class TransactionCreateRequest {
	private String id;
	private Long fromUserId;
	private Long toUserId;
	private Long amount;
	private Long fee;
	protected String bankCode;
	protected String verifyCode;
	private String content;
	private String status;
	private String signature;
	
	public TransactionCreateRequest() {
    	
    }

	public TransactionCreateRequest(String bankCode, Long fromUser, Long toUser, Long amount, Long fee, TransactionStatus status) {
		this.fromUserId = fromUser;
		this.toUserId = toUser;
		this.amount = amount;
		this.fee = fee;
		this.bankCode = bankCode;
		this.status = status.name();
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
