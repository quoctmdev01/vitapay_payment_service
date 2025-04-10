/**
 * 
 */
package vn.paytech.payment.entity;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import vn.paytech.payment.common.JConstants.Method;
import vn.paytech.payment.core.handler.PaymentProvider;

/**
 * @author Admin
 *
 */

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Table(schema = "merchant_schema", name = "payment_method")
public class PaymentMethodConfig {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long paymentMethodId;

	@Column(name = "payment_method_code")
	@Enumerated(EnumType.STRING)
	private Method paymentMethod;

	@Column(name = "payment_method_name")
	private String name;

	@Column(name = "payment_provider")
	@Enumerated(EnumType.STRING)
	private PaymentProvider paymentProvider;

	private String description;
	private int active;
	private String createdDate;

}
