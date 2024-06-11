package vn.paytech.payment.entity;

import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.Table;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * The persistent class for the tenant database table.
 * 
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "ipn_body_request_config", schema = "merchant_schema")
public class MerchantIpnBodyRequestConfig {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne
	@JoinColumn(name = "merchant_id")
	private Merchant merchant;

	private String key;
	private String status;
	
	public MerchantIpnBodyRequestConfig(Long id, String key, String status) {
		this.id = id;
		this.key = key;
		this.status = status;
	}
	
}
