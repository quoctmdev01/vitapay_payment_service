package vn.paytech.payment.io.promotion;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DataEVoucherRevert {
	String uuid;
	
//	@JsonProperty("request_id")
//	String requestId;
	
	List<DataEVoucherGetPromotionByCode> vouchers;
}
