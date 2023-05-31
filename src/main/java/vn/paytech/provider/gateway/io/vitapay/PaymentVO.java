package vn.paytech.provider.gateway.io.vitapay;

import java.io.Serializable;
import java.util.Date;

import com.fasterxml.jackson.annotation.JsonIgnore;

import lombok.Getter;
import lombok.Setter;
import vn.paytech.provider.gateway.common.JConstants.TransactionStatus;

@Getter
@Setter
public class PaymentVO implements Serializable {
	private String id;
	private Long amount;
	private VO type;
	private String payerId;
	private String payerName;
	private String cardNumber;
	private String token;
	private String expiryDate;
	private String bankCode;
	private String content;
	private String note;
	private String redirectUrl;
	private String redirectHtml;
	private VO status;
	private String responseCode;
	private String responseMessage;
	private Date createDate;
	private Date updateDate;
	private String settleId;
	private Date responseDate;
	private String requestId;

	public String toString() {
		return "TID [" + this.id + "] [" + this.amount + " VND]" + this.status;
	}

	public PaymentVO() {
	}

	public PaymentVO(String id) {
		this.id = id;
	}

	public PaymentVO(String id, Long amount) {
		this.id = id;
		this.amount = amount;
	}

	@JsonIgnore
	public boolean isCompleted() {
		return status != null && status.key.equals(TransactionStatus.COMPLETED.name());
	}

}
