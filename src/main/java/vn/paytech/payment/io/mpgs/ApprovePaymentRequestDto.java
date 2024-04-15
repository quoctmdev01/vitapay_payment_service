package vn.paytech.payment.io.mpgs;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(Include.NON_NULL)
public class ApprovePaymentRequestDto {

	private String apiOperation;
	private AuthenticationDto authentication;
	private OrderDto order;
	private SessionDto session;
	private SourceOfFundsDto sourceOfFunds;
	private TransactionDto transaction;
	private String result;
	private ResponseDto response;

}
