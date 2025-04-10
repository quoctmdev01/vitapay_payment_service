package vn.paytech.payment.entity;

import java.util.Date;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.PrePersist;
import javax.persistence.PreUpdate;
import javax.persistence.Table;

import org.springframework.beans.BeanUtils;

import com.fasterxml.jackson.annotation.JsonIgnore;

import lombok.Data;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JConstants.PaymentStatus;
import vn.paytech.payment.common.JConstants.TransactionType;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.io.vitapay.PaymentVO;
import vn.paytech.payment.io.vitapay.VO;
import vn.paytech.payment.utils.Utils;

@Entity
@Table(name = "payment", schema = "bank_schema")
@Data
public class Payment {
    
    @Id
    @Column(name = "id", nullable = false, length = 30)
    private String id;
    
    @Column(name = "ref_id", length = 100)
    private String refId;
    
    @Column(name = "parent_id", length = 30)
    private String parentId;
    
    @Column(name = "order_id", length = 30)
    private String orderId;
    
    @Column(name = "user_id")
    private Long userId;
    
    @Column(name = "amount", nullable = false)
    private Long amount;
    
    @Column(name = "status", length = 50)
    private String status;
    
    @Column(name = "payer_id", length = 20)
    private String payerId;
    
    @Column(name = "content", length = 200)
    private String content;
    
    @Column(name = "otp", length = 30)
    private String otp;
    
    @Column(name = "authorization_id", length = 100)
    private String authorizationId;
    
    @Column(name = "type", length = 50)
    private String type;
    
    @Column(name = "bank_code", length = 20)
    private String bankCode;
    
    @Column(name = "method", length = 50)
    private String method;
    
    @Column(name = "provider", length = 50)
    private String provider;
    
    private String bankAccountName;
    private String bankAccountNumber;
    private String cardNumber;
	private String cardBrand;
   	private String cardScheme;
	private String cardFundingMethod;
    
    @Column(name = "response_date")
    private Date responseDate;
    
    @Column(name = "response_code", length = 20)
    private String responseCode;
    
    @Column(name = "response_message", length = 200)
    private String responseMessage;
    
    @Column(name = "response_data", columnDefinition = "text default ''")
    private String responseData;
    
    @Column(name = "payer_name", length = 250)
    private String payerName;
    
    @Column(name = "payer_email", length = 50)
    private String payerEmail;
    
    @Column(name = "payer_identity", length = 20)
    private String payerIdentity;
    
    @Column(name = "payer_phone", length = 12)
    private String payerPhone;
    
    @Column(name = "token", length = 50)
    private String token;
    
    @Column(name = "expiry_date", length = 20)
    private String expiryDate;
    
    @Column(name = "create_date")
    private Date createDate;
    
    @Column(name = "update_date")
    private Date updateDate;
    
    @Column(name = "more_info", length = 200)
    private String moreInfo;
    
    @Column(name = "trans_time")
    private Date transTime;
    
    // Constructors, getters, setters, and other methods
    
    @PrePersist
	protected void onCreate() {
		createDate = new Date();
	}

	@PreUpdate
	protected void onUpdate() {
		updateDate = new Date();
	}
	
	public Payment() {
		
	}
	
	public void setStatus(String status) {
		if(Utils.isNotEmpty(this.content)) {
			this.content += " => " + status;
		}
		this.status = status;
	}
	
	public void setStatus(PaymentStatus status) {
		if(Utils.isNotEmpty(this.content)) {
			this.content += " => " + status.name();
		}
		this.status = status.name();
	}

	public Payment(Transaction transaction) {
		this.id = transaction.getId();
		this.orderId = transaction.getRefId();
		this.amount = transaction.getAmount() + transaction.getFee();
		this.type = transaction.getType();
		this.bankCode = transaction.getBankCode();
		this.method = transaction.getMethod();
	}
	
	public PaymentStatus validateStatus() {
		PaymentStatus paymentStatus = null;
		try {
			paymentStatus = PaymentStatus.valueOf(this.status);
		} catch (Exception e) {
			throw new RestException(CommonCode.SYSTEM_ERROR, "Lỗi hệ thống, trạng thái thanh toán không xác định");
		}
		if(paymentStatus == null) {
			throw new RestException(CommonCode.SYSTEM_ERROR, "Lỗi hệ thống, trạng thái thanh toán không xác định");
		}
		return paymentStatus;
	}
	
	@JsonIgnore
	public PaymentVO getVO() {
		PaymentVO response = new PaymentVO();
		BeanUtils.copyProperties(this, response);
		response.setStatus(new VO(status, PaymentStatus.valueOf(status).value));
		try {
			response.setType(new VO(status, TransactionType.valueOf(type).value));

		} catch (Exception e) {
			// TODO: handle exception
		}
		return response;
	}
}