package vn.paytech.payment.entity;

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
import vn.paytech.payment.common.JConstants.Status;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(schema = "merchant_schema", name = "issuer_routing")
public class IssuerRouting {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private int id;

	private String code;
	private String router;
	private String providerCode;
	private String sector;
	private String channel;

	@Enumerated(EnumType.STRING)
	private Status status;

}
