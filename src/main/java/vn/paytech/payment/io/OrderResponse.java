package vn.paytech.payment.io;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import vn.paytech.payment.entity.Order;

@Getter
@Setter
@AllArgsConstructor
public class OrderResponse {
	String status;
	String message;
	Order data;
	
	public OrderResponse() {
		
	}
}
