package vn.paytech.payment.entity;

import java.util.Date;

import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;
import javax.persistence.Temporal;
import javax.persistence.TemporalType;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(schema = "merchant_schema", name = "merchant_credential")
public class MerchantCredential {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private int id;

	private String channel;

	private String privateKey;

	private String publicKey;
	
	private String merchantPublicKey;

	private String secretKey;

	private String status;

    @Temporal(TemporalType.TIMESTAMP)
	private Date createdDate;

    @Temporal(TemporalType.TIMESTAMP)
	private Date updatedDate;

}
