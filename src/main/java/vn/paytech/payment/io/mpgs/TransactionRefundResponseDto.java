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
public class TransactionRefundResponseDto {

	private AuthorizeResponseDto authorizationResponse;
	private DeviceDto device;
	private String gatewayEntryPoint;
	private String merchant;
	private OrderDto order;
	private ResponseDto response;
	private String result;
	private SourceOfFundsDto sourceOfFunds;
	private String timeOfLastUpdate;
	private String timeOfRecord;
	private TransactionDto transaction;
	private String version;

}
