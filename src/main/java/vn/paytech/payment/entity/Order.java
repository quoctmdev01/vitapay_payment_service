package vn.paytech.payment.entity;

import java.util.Date;

import javax.persistence.CascadeType;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.NamedQuery;
import javax.persistence.Table;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import vn.paytech.payment.common.JConstants.OrderStatus;

@Entity
@Table(schema = "wallet_schema", name = "order")
@NamedQuery(name = "Order.findAll", query = "SELECT c FROM Order c")
@Getter
@Setter
@Data
public class Order {
	static Logger log = LoggerFactory.getLogger(Order.class.getName());
//	private static final long serialVersionUID = 1L;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private String id;
	private String customerId;
//	private String customerType;
	private Long merchantId;
//	private String merchantName;
	
	@ManyToOne(cascade= CascadeType.DETACH)
    @JoinColumn(name = "merchant_name", referencedColumnName = "name")
    private Provider provider;
	
//	private String serviceProviderRequest;
	private Long amount;
	private Long feeFromProvider;
	private String billId;
	private String refId;
	private String payerId;
	private String serviceProvider;
	private String providerCode;
	private String serviceCode;
	
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "discount_id")
	private Discount discount;
	
	private String payerName;
	private String payerEmail;
	private String payerPhone;
	private String payerAddress;
	private String referer;
	private String returnUrl;
	private String backUrl;
//	@NotBlank(message = "channel is empty")
	private String channel;
	private String data;
	private String ipAddress;
	private String status;
	private String type;
	private String moreInfo;
	
	private boolean saveToken;
	private String token;
	private String tokenType;
	
	private String memo;
	
	private Date availableOn;
	private Date createDate;
	private Date updateDate;
	
	private String ecollectTxnType;
	private String ecollectTxnIssuer;

	public Order() {
		
	}
	
	public void setStatus(String status) {
		this.status = status;
	}

	public void setStatus(OrderStatus status) {
		this.status = status.name();
	}
}
