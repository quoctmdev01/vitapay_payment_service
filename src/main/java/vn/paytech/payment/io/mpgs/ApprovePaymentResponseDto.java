package vn.paytech.payment.io.mpgs;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonInclude(Include.NON_NULL)
public class ApprovePaymentResponseDto {
	AuthenticationDto authentication;
	AuthorizeResponseDto authorizationResponse;
	DeviceDto device;
	String gatewayEntryPoint;
	String merchant;
	OrderDto order;
	ResponseDto response;
	String result;
	SourceOfFundsDto sourceOfFunds;
	String timeOfLastUpdate;
	String timeOfRecord;
	TransactionDto transaction;
	String version;
	ApprovePaymentResponseErrorDto error;
	RiskDto risk;
}
