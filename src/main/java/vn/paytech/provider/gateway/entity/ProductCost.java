package vn.paytech.provider.gateway.entity;

import java.time.LocalDateTime;

import javax.persistence.*;

import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "product_cost", schema = "wallet_schema",
uniqueConstraints = {
    @UniqueConstraint(name = "uc_provider_product_priority",
            columnNames = {"provider_code", "product_code", "priority"})
})
@Getter
@Setter
public class ProductCost {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "provider_code")
    private String providerCode;

    @Column(name = "product_code")
    private String productCode;

    @Column(name = "price")
    private Long price;

    @Column(name = "min")
    private Long min;

    @Column(name = "max")
    private Long max;

    @Column(name = "target_prefix")
    private String targetPrefix;

    @Column(name = "quantity")
    private Integer quantity;

    @Column(name = "priority")
    private Integer priority;

    @Column(name = "fix")
    private Long fix;

    @Column(name = "rate")
    private Double rate;
    
    @Column(name = "direct")
    private boolean direct;

    @Column(name = "active")
    private boolean active;

    @Column(name = "create_date")
    private LocalDateTime createDate;

    @Column(name = "update_date")
    private LocalDateTime updateDate;

    // Constructors, getters, setters, and other methods

    // ...
}