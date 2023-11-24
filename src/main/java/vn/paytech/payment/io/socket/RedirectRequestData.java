package vn.paytech.payment.io.socket;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import vn.paytech.payment.entity.Order;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RedirectRequestData {

	private Order order;
	
	private String url;
	
	
}
