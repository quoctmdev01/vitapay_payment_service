package vn.paytech.provider.gateway.entity;


import javax.persistence.CascadeType;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.NamedQuery;
import javax.persistence.OneToMany;
import javax.persistence.Table;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;
import java.util.List;

@Entity(name="WalletTemplate")
@Table(schema = "wallet_schema", name = "templates")
@Getter
@Setter
@Data
public class Template {
	@Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    private String description;

    private String status;

    @Column(name = "create_date")
    private LocalDateTime createDate;

    @Column(name = "update_date")
    private LocalDateTime updateDate;
    
    @OneToMany(mappedBy = "template", cascade = CascadeType.ALL)
    private List<TemplateSetting> templateSettings;
    
    @OneToMany(mappedBy = "template", cascade = CascadeType.ALL)
    private List<TemplateMerchantMapping> templateMerchantMappings;
}
