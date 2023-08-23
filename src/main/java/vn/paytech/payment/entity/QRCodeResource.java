package vn.paytech.payment.entity;

import java.util.Date;

import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "qr_code_resource", schema = "wallet_schema")
public class QRCodeResource {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private String orderId;

	private Long amount;
	
	private String paymentId;
	
	private String transactionId;

	private String resourceId;

	private String requestId;

	private String accountNumber;
	
	private String issuerId;
	
	private String type;
	
	private String idNo;
	
	private String memo;

	private String refer;

	private String fullname;

	private String phoneNumber;

	private String email;

	private String requestBody;

	private String responseBody;

	private Date createdTime;

	private Date updatedTime;

}
