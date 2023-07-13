package vn.paytech.payment.entity;

import java.util.Date;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import vn.paytech.payment.common.JConstants.InvoiceStatus;
import vn.paytech.payment.utils.Utils;

import javax.persistence.*;

@Entity
@Table(schema = "merchant_schema", name = "invoice")
@NamedQuery(name = "Invoice.findAll", query = "SELECT i FROM Invoice i")
@Getter
@Setter
@Data
public class Invoice {
	@Id
    @Column(name = "id")
    private String id;

    @Column(name = "merchant_id")
    private Integer merchantId;

    @Column(name = "provider_id", nullable = false)
    private Integer providerId;

    @Column(name = "amount", nullable = false)
    private Long amount;

    @Column(name = "discount_id")
    private Integer discountId;

    @Column(name = "status")
    private String status;

    @Column(name = "customer_id")
    private String customerId;

    @Column(name = "bill_id")
    private String billId;

    @Column(name = "payer_id")
    private String payerId;

    @Column(name = "payer_name")
    private String payerName;

    @Column(name = "payer_address")
    private String payerAddress;

    @Column(name = "order_id", nullable = false)
    private String orderId;

    @Column(name = "service_id")
    private Integer serviceId;

    @Column(name = "content")
    private String content;

    @Column(name = "type")
    private String type;

    @Column(name = "channel")
    private String channel;

    @Column(name = "data", columnDefinition = "text")
    private String data;

    @Column(name = "method")
    private String method;

    @Column(name = "ref_id")
    private String refId;

    @Column(name = "response_date")
    @Temporal(TemporalType.TIMESTAMP)
    private Date responseDate;

    @Column(name = "create_date")
    @Temporal(TemporalType.TIMESTAMP)
    private Date createDate;

    @Column(name = "update_date")
    @Temporal(TemporalType.TIMESTAMP)
    private Date updateDate;

    @Column(name = "response_data", columnDefinition = "text")
    private String responseData;

    @Column(name = "fee")
    private Long fee;
    
    public Invoice() {
    	
    }
    
    public Invoice(Transaction childTransaction, Order order) {
    	this.id = childTransaction.getId();
    	this.channel = order.getChannel();
		this.providerId = order.getProvider().getId();
		this.amount = childTransaction.getAmount();
		this.customerId = order.getCustomerId();
		this.payerId = order.getPayerId();
		this.payerName = order.getPayerName();
		this.payerAddress = order.getPayerAddress();
		this.orderId = order.getId();
		this.type = order.getProviderCode();
		this.data = order.getData();
		this.method = childTransaction.getMethod();
		this.createDate = new Date();
		this.updateDate = new Date();
    }

    public void setStatus(InvoiceStatus status) {
		if(Utils.isNotEmpty(this.content)) {
			this.content += " => " + status.name();
		}
		this.status = status.name();
	}
}




