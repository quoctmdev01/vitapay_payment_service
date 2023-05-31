package vn.paytech.provider.gateway.io;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import vn.paytech.provider.gateway.entity.Order;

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
