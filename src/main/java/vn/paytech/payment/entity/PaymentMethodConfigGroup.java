/**
 * 
 */
package vn.paytech.payment.entity;

import java.util.Date;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;
import javax.persistence.Temporal;
import javax.persistence.TemporalType;

import lombok.Data;
import vn.paytech.payment.common.JConstants.Method;
import vn.paytech.payment.core.handler.PaymentProvider;

@Entity
@Data
@Table(schema = "merchant_schema", name = "payment_method_group")
public class PaymentMethodConfigGroup {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private Long merchantId;

	@Column(name = "payment_method_code")
	@Enumerated(EnumType.STRING)
	private Method paymentMethod;
	
	@Column(name = "payment_provider")
	@Enumerated(EnumType.STRING)
	private PaymentProvider paymentProvider;
	
	private int active;

	@Temporal(TemporalType.TIMESTAMP)
	private Date createdDate;

}
