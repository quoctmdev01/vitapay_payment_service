package vn.paytech.provider.gateway.io.emoney;

import lombok.Setter;

import java.util.Date;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;

import lombok.Getter;

@Setter
@Getter
public class Resource {
	String resourceId;
    String accountId;
    String mappingId;
    String type;
    Long amount;
    String memo;
    String issuerId;
    String issuerName;
    String accountNumber;
    String accountName;
    String fullname;
    String email;
    String phoneNumber;
    String idNo;
    
    int active;
    
    @JsonDeserialize(using = CustomDateDeserializer.class)
    Date beginTime;
    
    @JsonDeserialize(using = CustomDateDeserializer.class)
    Date expiredTime;
    
    String qrCode;
}
