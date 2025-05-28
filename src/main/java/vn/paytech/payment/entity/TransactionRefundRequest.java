package vn.paytech.payment.entity;

import java.util.Date;
import java.util.List;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.JoinTable;
import javax.persistence.OneToMany;
import javax.persistence.Table;

import com.fasterxml.jackson.annotation.JsonIgnore;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import vn.paytech.payment.common.JConstants.TransactionRefundOperation;
import vn.paytech.payment.common.JConstants.TransactionRefundScope;
import vn.paytech.payment.common.JConstants.TransactionRefundStatus;
import vn.paytech.payment.common.JConstants.TransactionRefundType;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(schema = "wallet_schema", name = "transaction_refund_request")
public class TransactionRefundRequest {

	@Id
	private String id;

	@Column(name = "ref_id")
	private String refId;

	@Column(name = "transaction_id")
	private String transactionId;
	
	@Column(name = "method")
	private String method;
	
	@Column(name = "channel")
	private String channel;
	
	@Column(name = "bankCode")
	private String bankCode;
	
	@Column(name = "order_id")
	private String orderId;
	
	@Column(name = "amount")
	private Long amount;
	
	@Column(name = "user_fee")
	private Long userFee;
	
	@Column(name = "merchant_fee")
	private Long merchantFee;

	@Enumerated(EnumType.STRING)
	@Column(name = "status")
	private TransactionRefundStatus status;

	@Enumerated(EnumType.STRING)
	@Column(name = "type")
	private TransactionRefundType type;
	
	@Enumerated(EnumType.STRING)
	@Column(name = "refund_type")
	private TransactionRefundScope scope;
	
	@Enumerated(EnumType.STRING)
	@Column(name = "refund_operation")
	private TransactionRefundOperation operation;
	
	@Column(name = "account_id")
	private String accountId;

	@Column(name = "message")
	private String message;

	@Column(name = "reason")
	private String reason;

	@Column(name = "note")
	private String note;

	@Column(name = "request_user_id")
	private Integer requestUserId;

	@Column(name = "request_user_name")
	private String requestUserName;

	@Column(name = "created_time")
	private Date createdTime;

	@Column(name = "updated_time")
	private Date updatedTime;

	@Column(name = "reload")
	private int reload;
	
	@Column(name = "refund_request_id")
	private String refundRequestId;
	
	@Column(name = "refund_response_id")
	private String refundResponseId;
	
	@Column(name = "retryable_time")
	private Date retryableTime;
	
	@Column(name = "reload_time")
	private Date reloadTime;
	
	@Column(name = "reload_count")
	private int reloadCount;

	@JsonIgnore
	@OneToMany
	@JoinTable(name = "refund_fee_transaction", schema = "wallet_schema", joinColumns = @JoinColumn(name = "transaction_refund_request_id"), inverseJoinColumns = @JoinColumn(name = "transaction_id"))
	private List<Transaction> refundFeeTransactions;

	@Override
	public String toString() {
		return "TransactionRefundRequest [id=" + id + ", refId=" + refId + ", transactionId=" + transactionId
				+ ", amount=" + amount + ", status=" + status + ", type=" + type + ", accountId=" + accountId
				+ ", message=" + message + ", reason=" + reason + ", note=" + note + ", requestUserId=" + requestUserId
				+ ", requestUserName=" + requestUserName + ", createdTime=" + createdTime + ", updatedTime="
				+ updatedTime + ", reload=" + reload + "]";
	}

}
