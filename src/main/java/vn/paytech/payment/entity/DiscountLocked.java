package vn.paytech.payment.entity;

import java.io.Serializable;

import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.NamedQuery;
import javax.persistence.Table;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;

/**
 * The persistent class for the student database table.
 * 
 */
@Entity
@Table(schema = "wallet_schema", name = "discount_locked")
@NamedQuery(name = "DiscountLocked.findAll", query = "SELECT c FROM DiscountLocked c")
@Getter
@Setter
@Data
public class DiscountLocked implements Serializable {
	private static final long serialVersionUID = 1L;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;
	private String code;
	private Long amount;
	private String orderId;
	private String status;
}