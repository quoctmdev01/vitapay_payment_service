package vn.paytech.payment.io.promotion;

import java.util.List;

import javax.validation.constraints.NotNull;

import lombok.Getter;
import lombok.Setter;
import vn.paytech.payment.io.vitapay.OrderVO;

@Getter
@Setter
public class PromotionRequest {
	String orderId;
	
	@NotNull(message = "promotions_must_not_be_null")
	List<PromotionVO> promotions;
	
	int retryUnlockNum;
	
	int retryRevertNum;
	
	boolean repay;
	
	String signature;
	
	public PromotionRequest() {
		
	}
	
	public PromotionRequest(OrderVO order) {
		this.orderId = order.getId();
	}
}
