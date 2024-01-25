package vn.paytech.payment.io.promotion;

import java.util.Date;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PromotionVO {
	private String name;
	private String describe;
	private String code;
	private String serial;
	private String orderId;
	private String status;
	private String rawStatus;
	private String reason;
	private Long amount;
	private String createdBy;
	private String createdFor;
	private Long fromDate;
	private Long endDate;
	private Date createdAt;
	private Date updatedAt;
	private boolean success;
	
	public PromotionVO() {
		
	}

	public PromotionVO(DataEVoucherGetPromotionByCode promotion) {
		this.code = promotion.getCode();
		this.serial = promotion.getSerial();
		this.name = promotion.getName();
		this.amount = promotion.getDiscountAmount();
		this.describe = promotion.getDescribe();
		this.status = promotion.getStatus();
		this.createdFor = promotion.getCreatedFor();
		this.createdBy = promotion.getCreatedBy();
		this.endDate = promotion.getEndDate();
	}
	
//	public PromotionVO(TransactionBean bean) {
//		this.code = bean.getPromotionCode();
//		this.orderId = bean.getOrder().getId();
//	}
}
