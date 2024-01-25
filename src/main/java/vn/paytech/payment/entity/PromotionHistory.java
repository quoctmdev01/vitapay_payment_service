package vn.paytech.payment.entity;

import java.util.Date;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.PrePersist;
import javax.persistence.PreUpdate;
import javax.persistence.Table;
import javax.persistence.Temporal;
import javax.persistence.TemporalType;

import org.springframework.beans.BeanUtils;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import vn.paytech.payment.io.promotion.PromotionVO;

@Entity(name="PromotionHistory")
@Table(schema = "wallet_schema", name = "promotions_history")
@Getter
@Setter
@Data
public class PromotionHistory {
	@Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
	
	@Column(name = "trace_id")
    private String traceId;
	
	@ManyToOne
    @JoinColumn(name = "order_id")
    private Order order;
	
//	private String orderId;
	
	private String code;
	
	private String serial;
	
	private Long amount;
	
	private String status;
	
	private String rawStatus;
	
	private String reason;
	
	private String name;
	
	private String describe;
	
	private String createdBy;
	
	private String createdFor;
	
	@Temporal(TemporalType.TIMESTAMP)
	private Date fromDate;
	
	@Temporal(TemporalType.TIMESTAMP)
	private Date endDate;
	
	@Temporal(TemporalType.TIMESTAMP)
	private Date createDate;
	
	@Temporal(TemporalType.TIMESTAMP)
	private Date updateDate;
	
	@PrePersist
    protected void onCreate() {
        createDate = new Date();
    }

    @PreUpdate
    protected void onUpdate() {
        updateDate = new Date();
    }
    
    public PromotionHistory() {
    	
    }

	public PromotionHistory(PromotionVO promotionVO) {
		this.code = promotionVO.getCode();
		this.name = promotionVO.getName();
		this.describe = promotionVO.getDescribe();
		this.amount = promotionVO.getAmount();
		this.createdBy = promotionVO.getCreatedBy();
		this.createdFor = promotionVO.getCreatedFor();
		this.status = promotionVO.getStatus();
		this.reason = promotionVO.getReason();
		if(this.order == null)
			this.order = new Order();
		this.order.setId(promotionVO.getOrderId());
		this.serial = promotionVO.getSerial();
	}
	
	public PromotionHistory(Promotion promotion) {
		BeanUtils.copyProperties(promotion, this);
	}

	public PromotionVO getVO() {
		PromotionVO promotionVO = new PromotionVO();
		BeanUtils.copyProperties(this, promotionVO);
		return promotionVO;
	}
}
