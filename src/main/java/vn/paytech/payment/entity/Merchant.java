package vn.paytech.payment.entity;

import java.io.Serializable;
import java.util.Date;

import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;
import javax.persistence.Temporal;
import javax.persistence.TemporalType;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import vn.paytech.payment.common.JConstants.MerchantInitType;

/**
 * The persistent class for the tenant database table.
 * 
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "merchant", schema = "merchant_schema")
public class Merchant implements Serializable {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
	private String name;
	private String description;
	private String bankAccount;
	private String photo;
	private String type;
	private String address;
	private String status;

	@Temporal(TemporalType.TIMESTAMP)
	private Date createDate;

	@Temporal(TemporalType.TIMESTAMP)
	private Date updateDate;

	private String fullName;
	private String representativeName;
	private String taxId;
	private String legalEntityClassification;
	private String businessRegistrationCode;
	private String partnerPhone;
	private String partnerEmail;
	private String businessType;
	private String contractDate;
	private String settlementPeriod;
	private String contractResponsibleName;
	private String contractResponsiblePhone;
	private boolean internationalCardToken;
	private boolean domesticCardToken;
	private boolean domesticCardTokenDisplay;
	private boolean sendEmailDaily;
	private boolean sendEmailMonthly;
	private String contractResponsibleEmail;
	
	private String mpgsIdentifier;
	private String mpgsRegisteredName;
	private String mpgsTradingName;
	private String mpgsBankIndustryCode;
	private String city;
	private String company;
	private String country;
	private String street;
	private String channel;

	private String privateKey;
	private String publicKey;
	private String merchantPublicKey;
	private String merchantPrivateKey;
	private String secretKey;
	private String ipnEndpoint;
	private boolean enablePostPaymentRedirect;
	private boolean enableVoucher;
	
	private boolean enableFreeMinAmountNapas;
	
	@Enumerated(EnumType.STRING)
	private MerchantInitType initType;
	
	private String merchantConfig;
	
	private String zalopaySubAppId;
	
}
