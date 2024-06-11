package vn.paytech.payment.entity;

import java.util.Date;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * The persistent class for the student database table.
 * 
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(schema = "bank_schema", name = "payment_napas")
public class NapasPayment {

	@Id
	private String id;

	private String transId;
	private String merchantName;
	private String description;
	private Long amount;
	private String customerId;
	private String payerId;
	private String payerName;
	private String payerAddress;
	private String deviceId;
	private String ipAddress;
	private String apiOperation;
	private int type;
	private String channel;
	private String linkType;
	private String otpNumber;
	private String moreInfo;
	private String secureCode;
	private String token;
	private String responseCode;
	private String responseTxn;
	private String responseMessage;
	private String resRedirectUrl;
	private String resMoreInfo;
	private String bankCode;
	private String ipnRespCode;
	private String ipnRespTxn;
	private String username;
	private String bankAccountName;
    private String bankAccountNumber;
	private String cardNumber;
	private String cardDate;
	private String method;
	private String returnUrl;
	private String cancelUrl;
	private Date responseDate;
	private Date createDate;
	private Date updateDate;
	private boolean isSave;
	private int napasServiceId;
	private boolean linkNapas;
	private Long userId;

}