package vn.paytech.payment.entity;

import java.util.Date;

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
import javax.persistence.UniqueConstraint;

import org.springframework.beans.BeanUtils;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonIgnore;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import vn.paytech.payment.io.promotion.PromotionVO;

@Entity(name="Promotion")
@Table(schema = "wallet_schema", name = "promotions", uniqueConstraints = {
	    @UniqueConstraint(columnNames = {"code", "order_id"})
})
@Getter
@Setter
@Data
public class Promotion {
	@Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
	
	@ManyToOne
    @JoinColumn(name = "order_id")
	@JsonBackReference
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
	
	private Long startDate;
	
	private Long endDate;
	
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
    
    public Promotion() {
    	
    }
    
	public Promotion(PromotionVO promotionVO) {
		this.code = promotionVO.getCode();
		this.name = promotionVO.getName();
		this.describe = promotionVO.getDescribe();
		this.amount = promotionVO.getAmount();
		this.createdBy = promotionVO.getCreatedBy();
		this.createdFor = promotionVO.getCreatedFor();
		this.status = promotionVO.getStatus();
		this.rawStatus = promotionVO.getRawStatus();
		this.reason = promotionVO.getReason();
		if(this.order == null)
			this.order = new Order();
		this.order.setId(promotionVO.getOrderId());
		this.serial = promotionVO.getSerial();
		this.endDate = promotionVO.getEndDate();
	}
	
	@JsonIgnore
	public PromotionVO getVO() {
		PromotionVO promotionVO = new PromotionVO();
		BeanUtils.copyProperties(this, promotionVO);
		promotionVO.setOrderId(order != null ? order.getId() : null);
		return promotionVO;
	}

	public Promotion(Long id, String code, String serial, Long amount, String status) {
		this.id = id;
		this.code = code;
		this.serial = serial;
		this.amount = amount;
		this.status = status;
	}
}
