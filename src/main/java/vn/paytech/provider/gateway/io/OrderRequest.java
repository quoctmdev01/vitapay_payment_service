package vn.paytech.provider.gateway.io;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class OrderRequest {
	String id;
	String signature;
	
	public OrderRequest(String id) {
		this.id = id;
	}
}
