/**
 * 
 */
package vn.paytech.payment.entity;

import java.io.Serializable;
import java.util.Date;

import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.NamedQuery;
import javax.persistence.Table;
import javax.persistence.Temporal;
import javax.persistence.TemporalType;

import lombok.Getter;
import lombok.Setter;

/**
 * @author paytechdev
 *
 */
@Entity
@Table(schema = "wallet_schema", name = "discount_config")
@NamedQuery(name = "DiscountConfig.findAll", query = "SELECT c FROM DiscountConfig c")
@Getter
@Setter
public class DiscountConfig  implements Serializable {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
	private String name;
	private String description;
	private String merchant;
	private Long balance = 0L;
	private String status;
	@Temporal(TemporalType.TIMESTAMP)
	private Date fromDate;
	@Temporal(TemporalType.TIMESTAMP)
	private Date endDate;
	@Temporal(TemporalType.TIMESTAMP)
	private Date createDate;
	@Temporal(TemporalType.TIMESTAMP)
	private Date updateDate;
	
	private boolean mandatoryDeclare;
	
	public DiscountConfig() {
		
	}
	
}
