package vn.paytech.provider.gateway.io;

import java.time.LocalDateTime;

import lombok.Getter;
import lombok.Setter;
import vn.paytech.provider.gateway.entity.Template;
import vn.paytech.provider.gateway.entity.TemplateMerchantMapping;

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

    private Integer priorityLevel;

    private String status;

    private LocalDateTime createDate;

    private LocalDateTime updateDate;
    
    private TemplateMerchantMapping templateMerchantMapping;
}
