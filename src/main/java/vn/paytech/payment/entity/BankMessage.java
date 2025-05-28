package vn.paytech.payment.entity;

import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.NamedQuery;
import javax.persistence.Table;

import org.springframework.data.querydsl.binding.QuerydslPredicate;

import lombok.Getter;
import lombok.Setter;

/**
 * @author paytechdev
 *
 */
@Entity
@Getter
@Setter
@Table(name = "bank_message", schema = "bank_schema")
@NamedQuery(name = "BankMessage.findAll", query = "select d from BankMessage d")
public class BankMessage {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private int id;
	private String bankCode;
	private String status;
	private String bankResponseCode;
	private String bankResponseMessage;
	private String type;
	private String paytechCode;
	private String paytechMessage;
}
