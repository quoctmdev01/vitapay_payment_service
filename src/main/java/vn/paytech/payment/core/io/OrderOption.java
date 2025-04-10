package vn.paytech.payment.core.io;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderOption {

	private String requestId;
	private String partnerCode;
	private String requestTime;
	private String signature;
	
	private String ipAddress;
	private boolean saveToken;
	
}
