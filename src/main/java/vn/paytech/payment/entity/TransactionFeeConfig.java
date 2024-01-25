package vn.paytech.payment.entity;

import java.io.Serializable;
import java.sql.Timestamp;
import java.util.Date;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.NamedQuery;
import javax.persistence.Table;
import javax.persistence.Temporal;
import javax.persistence.TemporalType;

import lombok.Getter;
import lombok.Setter;

@Entity
@Table(schema="wallet_schema", name="transaction_fee_config")
@NamedQuery(name="TransactionFeeConfig.findAll", query="SELECT c FROM TransactionFeeConfig c")
@Getter
@Setter
public class TransactionFeeConfig implements Serializable {
	// Begin 2021-12-15 PAYT-7 AnhLv - phí rút tiền ví
	@Id
	private String id;
	private String transactionType;
	private String feeType;
	private String feeValue;
	private long feeFixedValue;
	private String period;
	private int amountMin;
	private int amountMax;
	private int counterMin;
	private int counterMax;
	private int testUserId;
	
	private Timestamp startTime;
//	@Temporal(TemporalType.TIMESTAMP)
//	private Date to;
	
	@Column(columnDefinition = "varchar(30) default 'INACTIVE'")
	private String status;
	private String merchant;
//	private String channel;
	
	@Temporal(TemporalType.TIMESTAMP)
	private Date createDate;
	@Temporal(TemporalType.TIMESTAMP)
	private Date updateDate;
	
	public TransactionFeeConfig() {
	}
	//End
}
