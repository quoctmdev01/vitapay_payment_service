package vn.paytech.payment.entity;

import java.io.Serializable;

import javax.persistence.CascadeType;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.NamedQuery;
import javax.persistence.Table;
import javax.validation.constraints.NotNull;

import org.hibernate.validator.constraints.Length;

import lombok.Getter;
import lombok.Setter;
import vn.paytech.payment.common.JConstants.RoutingStatus;

/**
 * 
 * @author paytechdev
 *
 */
@Entity
@Table(schema = "merchant_schema", name = "routing")
@NamedQuery(name = "Routing.findAll", query = "SELECT c FROM Routing c")
@Getter
@Setter
public class Routing implements Serializable {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private int id;

	@NotNull
	@Length(max = 20)
	private String router;

	@ManyToOne(cascade = CascadeType.DETACH)
	@JoinColumn(name = "provider_id")
	private Provider provider;

	private String channel;

	private String status;

	private String maintainData;

	private String ecollectTxnType;
	private String ecollectTxnIssuer;
	private String serviceCode;

	public RoutingStatus getStatus() {
		return RoutingStatus.valueOf(this.status);
	}

}
