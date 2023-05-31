package vn.paytech.provider.gateway.entity;

import javax.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "product_price", schema = "wallet_schema",
	uniqueConstraints = {
	    @UniqueConstraint(name = "uc_template_product_priority", columnNames = {"template_id", "product_code", "priority"})
	}
)
public class ProductPrice {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "template_id")
    private Long templateId;

    @Column(name = "product_code")
    private String productCode;

    @Column(name = "price")
    private Long price;

    @Column(name = "min")
    private Long min;

    @Column(name = "max")
    private Long max;

    @Column(name = "quantity")
    private Integer quantity;

    @Column(name = "priority")
    private Integer priority;

    @Column(name = "fix")
    private Long fix;

    @Column(name = "rate")
    private Double rate;

    @Column(name = "active")
    private Boolean active;

    @Column(name = "create_date")
    private LocalDateTime createDate;

    @Column(name = "update_date")
    private LocalDateTime updateDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "template_id", referencedColumnName = "id", insertable = false, updatable = false)
    private Template template;

    // Constructors, getters, setters, and other methods

    // ...
}
