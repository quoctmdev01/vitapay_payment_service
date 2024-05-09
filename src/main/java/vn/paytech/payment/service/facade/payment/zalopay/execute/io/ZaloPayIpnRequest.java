package vn.paytech.payment.service.facade.payment.zalopay.execute.io;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ZaloPayIpnRequest {

	private String data;
	private String mac;
	private int type;

}
