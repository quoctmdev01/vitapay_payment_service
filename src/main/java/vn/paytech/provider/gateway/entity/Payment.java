package vn.paytech.provider.gateway.entity;

import javax.persistence.*;

import lombok.Data;

import java.util.Date;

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
    
    @Column(name = "card_number", length = 50)
    private String cardNumber;
    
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
}