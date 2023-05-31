package vn.paytech.provider.gateway.entity;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.NamedQuery;
import javax.persistence.OneToMany;
import javax.persistence.Table;
import javax.persistence.Temporal;
import javax.persistence.TemporalType;

import org.hibernate.validator.constraints.Length;

import lombok.Getter;
import lombok.Setter;

@Entity
@Table(schema="merchant_schema", name="provider")
@NamedQuery(name="Provider.findAll", query="SELECT c FROM Provider c")
@Getter
@Setter
public class Provider implements Serializable {
	@Id
	@GeneratedValue(strategy=GenerationType.IDENTITY)
	private int id;
	private String name; 
	private String description; 
	private String bankAccount;
	@Length( max = 1024)
	private String photo;	
	private String type;
	private String address;
	private String subject;	
	private String content;	
	@Temporal(TemporalType.TIMESTAMP)
	private Date createDate;
	@Temporal(TemporalType.TIMESTAMP)
	private Date updateDate;
	private String status;
	private boolean isPartialPayment;

}
