package vn.paytech.provider.gateway.entity;

import java.util.Date;

import org.springframework.beans.BeanUtils;

import com.fasterxml.jackson.annotation.JsonCreator;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import vn.paytech.provider.gateway.common.JConstants.TransactionStatus;
import vn.paytech.provider.gateway.io.TransactionCreateRequest;
import vn.paytech.provider.gateway.io.TransactionCreateResponse;

import javax.persistence.*;

@Entity
@Table(schema = "wallet_schema", name = "transaction")
@NamedQuery(name = "Transaction.findAll", query = "SELECT c FROM Transaction c")
@Getter
@Setter
@Data
public class Transaction {
	@Id
    @Column(name = "id")
	@GeneratedValue(strategy = GenerationType.IDENTITY)
    private String id;
    
    @Column(name = "from_user_id")
    private Long fromUserId;
    
    @Column(name = "to_user_id")
    private Long toUserId;
    
    @Column(name = "amount", nullable = false)
    private Long amount;
    
    @Column(name = "fee")
    private Long fee;
    
    @Column(name = "discount")
    private Long discount;
    
    @Column(name = "type")
    private String type;
    
    @Column(name = "method")
    private String method;
    
    @Column(name = "bank_code")
    private String bankCode;
    
    @Column(name = "fee_type")
    private String feeType;
    
    @Column(name = "transfer_type")
    private String transferType;
    
    @Column(name = "content")
    private String content;
    
    @Column(name = "data")
    private String data;
    
    @Column(name = "parent_id")
    private String parentId;
    
    @Column(name = "channel")
    private String channel;
    
    @Column(name = "verify_code")
    private String verifyCode;
    
    @Column(name = "verify_count")
    private Integer verifyCount;
    
    @Column(name = "user_namev1")
    private String userNameV1;
    
    @Column(name = "from_idv1")
    private String fromIdV1;
    
    @Column(name = "to_idv1")
    private String toIdV1;
    
    @Column(name = "ref_id")
    private String refId;
    
    @Column(name = "card_numberv1")
    private String cardNumberV1;
    
    @Column(name = "holder_namev1")
    private String holderNameV1;
    
    @Column(name = "status")
    private String status;
    
    @Column(name = "create_date")
    private Date createDate;
    
    @Column(name = "update_date")
    private Date updateDate;
    
    @Column(name = "edit_user_id")
    private Long editUserId;
    
    @Column(name = "note")
    private String note;

    // constructors, getters and setters
    
    public Transaction() {
    	
    }
    
    public Transaction(TransactionCreateRequest request) {
		BeanUtils.copyProperties(request, this);
//		this.status = request.getStatus();
		this.createDate = new Date();
		this.updateDate = new Date();
	}
    
    public void setStatus(String status) {
		this.status = status;
	}

	public void setStatus(TransactionStatus status) {
		this.status = status.name();
	}
}
