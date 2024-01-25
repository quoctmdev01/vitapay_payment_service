package vn.paytech.payment.io.promotion;

import lombok.Setter;

import java.util.List;

import lombok.Getter;

@Getter
@Setter
public class DataEVoucherCheckAndLock {
	@Getter
	@Setter
	public class Success {
		int count;
		List<DataEVoucherGetPromotionByCode> data;
	}
	
	@Getter
	@Setter
	public class Failed {
		int count;
		List<DataEVoucherGetPromotionByCode> data;
	}
	
	String uuid;
	Success success;
	Failed failed;
}
