package vn.paytech.payment.io.mpgs;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CreateTokenResponseDto {

	private DeviceDto device;
	private String repositoryId;
	private ResponseDto response;
	private String result;
	private SourceOfFundsDto2 sourceOfFunds;
	private String status;
	private String token;
	private UsageDto usage;
	private String verificationStrategy;

}
