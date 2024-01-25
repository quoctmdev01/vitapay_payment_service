package vn.paytech.payment.io.projection;

import java.util.Date;

import vn.paytech.payment.common.JConstants.CardTokenStatus;
import vn.paytech.payment.common.JConstants.TokenType;

public interface CardTokenProjection {

	String getId();

	String getCustomerId();

	String getChannel();

	String getBankCode();

	String getBankIssue();

	String getBankAccountName();

	String getCardNumber();

	String getCardDate();

	String getCardBrand();

	String getCardFundingMethod();

	String getCardScheme();

	CardTokenStatus getStatus();

	String getMerchantToken();
	
	TokenType getTokenType();

	Date getCreateDate();

}
