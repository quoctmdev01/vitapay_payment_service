/**
 * 
 */
package vn.paytech.payment.entity;

import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;

import lombok.Data;

@Entity
@Table(schema = "bank_schema", name = "napas_service")
@Data
public class NapasRouting {
	
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private int id;
	
	private String name;
	
	private int type;
	
	private String channel;
	
	private String providerCode;
	
}
