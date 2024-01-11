package vn.paytech.payment.entity;

import lombok.Data;
import vn.paytech.payment.io.TemplateSettingVO;

import javax.persistence.*;

import org.springframework.beans.BeanUtils;

import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "template_settings", schema = "wallet_schema")
public class TemplateSetting {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne
    @JoinColumn(name = "template_id")
    private Template template;

    @Column(name = "payment_method")
    private String paymentMethod;

    @Column(name = "min_amount")
    private Long minAmount;

    @Column(name = "max_amount")
    private Long maxAmount;

    @Column(name = "transaction_processing_fee")
    private Long transactionProcessingFee;

    @Column(name = "payment_fee")
    private Double paymentFee;

    @Column(name = "refund_processing_fee")
    private Long refundProcessingFee;

    @Column(name = "refund_fee")
    private Double refundFee;
    
    @Column(name = "user_fee_percent")
    private Double userFeePercent;
    
    @Column(name = "user_refund_fee_percent")
    private Double userRefundFeePercent;

    @Column(name = "priority_level")
    private Integer priorityLevel;

    @Column(name = "status")
    private String status;

    @Column(name = "create_date")
    private LocalDateTime createDate;

    @Column(name = "update_date")
    private LocalDateTime updateDate;
    
    public TemplateSettingVO getVO() {
    	TemplateSettingVO tempVO = new TemplateSettingVO();
    	BeanUtils.copyProperties(this, tempVO);
    	return tempVO;
    }
}
