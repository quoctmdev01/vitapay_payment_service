package vn.paytech.payment.io.promotion;

import java.util.Date;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Getter;
import lombok.Setter;
import vn.paytech.payment.common.JCode.PromotionCode;
import vn.paytech.payment.common.JConstants.PromotionStatus;
import vn.paytech.payment.common.JConstants.ProviderPromotionStatus;
import vn.paytech.payment.exception.RestException;

@Getter
@Setter
public class DataEVoucherGetPromotionByCode {
	String id;
	String name;
	String code;
	String serial;
	String describe;
	
//	@JsonProperty("start_date")
//	Long startDate;
	
	@JsonProperty("end_date")
	Long endDate;
	
	@JsonProperty("discount_amount")
	Long discountAmount;
	
	String status;
	
	String reason;
	
	@JsonProperty("customer_id")
	String customerId;
	
	@JsonProperty("lock_uuid")
	String lockUuid;
	
	@JsonProperty("created_by")
	String createdBy;
	
	@JsonProperty("created_for")
	String createdFor;
	
	@JsonProperty("created_at")
	Date createdAt;
	
	@JsonProperty("updated_at")
	Date updatedAt;
	
	public DataEVoucherGetPromotionByCode() {
		
	}
	
	public DataEVoucherGetPromotionByCode(PromotionVO promotion) {
		this.name = promotion.getName();
		this.code = promotion.getCode();
		this.serial = promotion.getSerial();
		this.describe = promotion.getDescribe();
		this.discountAmount = promotion.getAmount();
		this.status = promotion.getRawStatus();
		this.createdBy = promotion.getCreatedBy();
		this.createdFor = promotion.getCreatedFor();
		this.createdAt = promotion.getCreatedAt();
		this.updatedAt = promotion.getUpdatedAt();
	}
	
	public String getRawStatus() {
		return this.status;
	}
		
	public String getStatus() {
		ProviderPromotionStatus status = ProviderPromotionStatus.valueOf(this.status);
		switch (status) {
		case not_exist:
			return PromotionStatus.NOT_FOUND.name();
		case generated:
			return PromotionStatus.CREATED.name();
		case issued:
			return PromotionStatus.AUTHORIZED.name();
		case processing:
			return PromotionStatus.LOCKED.name();
		case consumed:
			return PromotionStatus.APPROVED.name();
		case evicted:
			return PromotionStatus.REVERTED.name();
		case expired:
			return PromotionStatus.EXPIRED.name();
		default:
			throw new RestException(PromotionCode.STATUS_UNKNOWN.code, "Trạng thái của evoucher không hợp lệ, vui lòng liên hệ với CSKH để được hỗ trợ.");
		}
	}
}
