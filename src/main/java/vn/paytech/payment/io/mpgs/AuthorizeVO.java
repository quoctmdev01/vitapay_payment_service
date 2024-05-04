package vn.paytech.payment.io.mpgs;

import java.io.Serializable;

import lombok.Getter;
import lombok.Setter;

/**
 * @paytech.vn
 */
@Getter
@Setter
public class AuthorizeVO implements Serializable{
	
	private String id;
	private String redirectUrl;
	private String redirectHtml;
	private String bankCode;
	private String status;
	private Long amount = 0L;
	private String authType;
	private String method;
	private Long fee = 0L;
	private Long discount = 0L;
	//Payment Data
	private int isDvc;
	private int dataValidationFail;
	private String returnUrl;
	private boolean requireOTP;
	private String content;
	
	public String toString() {
		return this.id + "," + this.status;
	}
	
	public AuthorizeVO() {
	}
	
	public AuthorizeVO(String id, int isDvc, int dataValidationFail, String returnUrl, boolean requireOTP) {
		this.id = id;
		this.isDvc = isDvc;
		this.dataValidationFail = dataValidationFail;
		this.returnUrl = returnUrl;
		this.requireOTP = requireOTP;
	}
	
	public Long getTotal() {
		if (amount == null) {
			amount = 0L;
		}
		if (fee == null) {
			fee = 0L;
		}
		if (discount == null) {
			discount = 0L;
		}
		return amount + fee - discount;
	}
}
