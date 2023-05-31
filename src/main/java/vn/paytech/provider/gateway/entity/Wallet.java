package vn.paytech.provider.gateway.entity;

import java.util.Date;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.NamedQuery;
import javax.persistence.Table;
import javax.persistence.Temporal;
import javax.persistence.TemporalType;

import lombok.Getter;
import lombok.Setter;

@Entity
@Table(schema="wallet_schema", name="wallet")
@NamedQuery(name="Wallet.findAll", query="SELECT c FROM Wallet c")
@Getter
@Setter
public class Wallet {
	@Id
	private Long id;
	private Long balance;
	private Long waiting;
	private Long pending;
	private Long freezing;
	private String secret;
	private String type;
	private String status;
	@Temporal(TemporalType.TIMESTAMP)
	private Date createDate;
	@Temporal(TemporalType.TIMESTAMP)
	private Date updateDate;

	public Wallet() {
	}
}
