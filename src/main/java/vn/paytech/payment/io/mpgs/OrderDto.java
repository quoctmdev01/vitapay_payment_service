package vn.paytech.payment.io.mpgs;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonInclude(Include.NON_DEFAULT)
public class OrderDto {
	String authenticationStatus;
	String creationTime;
	String id;
	String lastUpdatedTime;
	String merchantCategoryCode;
	String status;
	long totalAuthorizedAmount;
	long totalCapturedAmount;
	String totalRefundedAmount;
	String currency;
	
	// bổ sung submerchant
	@JsonInclude(Include.NON_NULL)
	SubMerchantDto subMerchant;
	
	long amount;
	long fee;
	String reference;
	ValueTransferDto valueTransfer;
	ChargeBackDto chargeback;
	long merchantAmount;
	String merchantCurrency;
}
