/**
 * 
 */
package vn.paytech.payment.entity;

import java.util.Date;

import javax.persistence.Column;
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
import vn.paytech.payment.common.JConstants.CardTokenStatus;
import vn.paytech.payment.common.JConstants.TokenType;

/**
 * @author paytechdev
 *
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "card_token", schema = "bank_schema")
public class CardToken {

	@Id
	@Column
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private String id;

	private String customerId;
	private String channel;
	private String paymentId;
	private String refId;
	private String bankCode;
	private String bankIssue;
	private String bankAccountName;
	private String bankAccountNumber;
	private String cardNumber;
	private String cardDate;
	private String cardBrand;
	private String cardFundingMethod;
	private String cardScheme;
	private String prefix;
	
	@Enumerated(EnumType.STRING)
	private CardTokenStatus status;
	
	private String token;
	
	private String merchantToken;
	
	@Enumerated(EnumType.STRING)
	private TokenType tokenType;
	
	private String cardSecurityCode;
	
	private String authorizationId;

	@Temporal(TemporalType.TIMESTAMP)
	private Date createDate;

	@Temporal(TemporalType.TIMESTAMP)
	private Date updateDate;

}
