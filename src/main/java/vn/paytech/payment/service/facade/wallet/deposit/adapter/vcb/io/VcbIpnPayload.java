package vn.paytech.payment.service.facade.wallet.deposit.adapter.vcb.io;

import javax.validation.constraints.NotBlank;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class VcbIpnPayload {

	@NotBlank(message = "payload.id must not be blank")
	private String id;

	@JsonProperty("response_code")
	@NotBlank(message = "payload.response_code must not be blank")
	private String responseCode;

	@JsonProperty("response_desc")
	@NotBlank(message = "payload.response_desc must not be blank")
	private String responseDesc;

	@JsonProperty("user_id")
	private String userId;

	private String mobile;

	@JsonProperty("trans_id")
	@NotBlank(message = "payload.trans_id must not be blank")
	private String transId;

	@JsonProperty("merchant_txn_ref")
	@NotBlank(message = "payload.merchant_txn_ref must not be blank")
	private String merchantTxnRef;

	@JsonProperty("approval_code")
	private String approvalCode;

	@NotBlank(message = "payload.state must not be blank")
	private String state;

}