package vn.paytech.payment.io.emoney;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class EmoneyIpnResponse {

	private EmoneyIpnResponseCode code;
	private String message;

}
