package vn.paytech.provider.gateway.entity;

import lombok.Data;

import java.time.LocalDateTime;

import javax.persistence.*;

@Data
@Entity
@Table(schema = "wallet_schema", name = "template_merchant_mapping")
public class TemplateMerchantMapping {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "merchant_name")
    private String merchantName;

//    @Column(name = "template_id")
//    private Long templateId;
    
    @ManyToOne
    @JoinColumn(name = "template_id")
    private Template template;

    @Column(name = "start_time")
    private LocalDateTime startTime;

    @Column(name = "end_time")
    private LocalDateTime endTime;

    private Integer priority;
    
    @Column(name = "qrcode_expiry_time")
    private Integer qrCodeExpiryTime;
    
    @Column(name = "operation_expiry_time")
    private Integer operationExpiryTime;

    private String status;

    @Column(name = "create_date", columnDefinition = "TIMESTAMP DEFAULT CURRENT_TIMESTAMP")
    private LocalDateTime createDate;

    @Column(name = "update_date", columnDefinition = "TIMESTAMP DEFAULT CURRENT_TIMESTAMP")
    private LocalDateTime updateDate;
}
