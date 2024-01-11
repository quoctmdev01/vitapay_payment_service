package vn.paytech.payment.io;

import java.time.LocalDateTime;

import lombok.Getter;
import lombok.Setter;
import vn.paytech.payment.entity.Template;
import vn.paytech.payment.entity.TemplateMerchantMapping;

@Getter
@Setter
public class TemplateSettingVO {
	private Long id;
	
	private Template template;

    private String paymentMethod;

    private Long minAmount;

    private Long maxAmount;

    private Long transactionProcessingFee;

    private Double paymentFee;

    private Long refundProcessingFee;

    private Double refundFee;
    
    private Double userFeePercent;
    
    private Double userRefundFeePercent;

    private Integer priorityLevel;

    private String status;

    private LocalDateTime createDate;

    private LocalDateTime updateDate;
    
    private TemplateMerchantMapping templateMerchantMapping;
}
