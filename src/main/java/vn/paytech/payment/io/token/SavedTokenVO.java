package vn.paytech.payment.io.token;

import java.util.Date;

import com.fasterxml.jackson.annotation.JsonIgnore;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import vn.paytech.payment.common.JConstants.CardTokenStatus;
import vn.paytech.payment.common.JConstants.TokenType;
import vn.paytech.payment.entity.CardToken;
import vn.paytech.payment.io.projection.CardTokenProjection;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SavedTokenVO {

	private String id;
	private String customerId;
	private String channel;
	private String bankCode;
	private String bankIssue;
	private String bankAccountName;
	private String cardNumber;
	private String cardDate;
	private String cardBrand;
	private String cardFundingMethod;
	private String cardScheme;
	private CardTokenStatus status;
	private String token;
	private TokenType tokenType;
	private Date createDate;
	
	@JsonIgnore
	private boolean result;
	
	public SavedTokenVO(boolean result) {
		this.result = result;
	}

	public SavedTokenVO(CardTokenProjection projection) {
		this.id = projection.getId();
		this.customerId = projection.getCustomerId();
		this.channel = projection.getChannel();
		this.bankCode = projection.getBankCode();
		this.bankIssue = projection.getBankIssue();
		this.bankAccountName = projection.getBankAccountName();
		this.cardNumber = projection.getCardNumber();
		this.cardDate = projection.getCardDate();
		this.cardBrand = projection.getCardBrand();
		this.cardFundingMethod = projection.getCardFundingMethod();
		this.cardScheme = projection.getCardScheme();
		this.status = projection.getStatus();
		this.token = projection.getMerchantToken();
		this.tokenType = projection.getTokenType();
		this.createDate = projection.getCreateDate();
	}

	public SavedTokenVO(CardToken cardToken) {
		this.id = cardToken.getId();
		this.customerId = cardToken.getCustomerId();
		this.channel = cardToken.getChannel();
		this.bankCode = cardToken.getBankCode();
		this.bankIssue = cardToken.getBankIssue();
		this.bankAccountName = cardToken.getBankAccountName();
		this.cardNumber = cardToken.getCardNumber();
		this.cardDate = cardToken.getCardDate();
		this.cardBrand = cardToken.getCardBrand();
		this.cardFundingMethod = cardToken.getCardFundingMethod();
		this.cardScheme = cardToken.getCardScheme();
		this.status = cardToken.getStatus();
		this.token = cardToken.getMerchantToken();
		this.tokenType = cardToken.getTokenType();
		this.createDate = cardToken.getCreateDate();
		this.result = true;
	}

}
