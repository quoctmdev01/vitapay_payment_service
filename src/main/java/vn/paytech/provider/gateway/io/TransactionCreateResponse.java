package vn.paytech.provider.gateway.io;

import java.util.Date;
import org.springframework.beans.BeanUtils;

import com.fasterxml.jackson.annotation.JsonCreator;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import vn.paytech.provider.gateway.entity.Transaction;

@Getter
@Setter
@Data
public class TransactionCreateResponse {
    private String id;
    
    private Long fromUserId;
    
    private Long toUserId;
    
    private Long amount;
    
    private Long fee;
    
    private Long discount;
    
    private String type;
    
    private String method;
    
    private String bankCode;
    
    private String feeType;
    
    private String transferType;
    
    private String content;
    
    private String data;
    
    private String parentId;
    
    private String channel;
    
    private String verifyCode;
    
    private Integer verifyCount;
    
    private String userNameV1;
    
    private String fromIdV1;
    
    private String toIdV1;
    
    private String refId;
    
    private String cardNumberV1;
    
    private String holderNameV1;
    
    private String status;
    
    private Date createDate;
    
    private Date updateDate;
    
    private Long editUserId;
    
    private String note;
    
    public TransactionCreateResponse() {
    	
    }
	
	public TransactionCreateResponse(Transaction transaction) {
		BeanUtils.copyProperties(transaction, this);
	}
}
