package vn.paytech.payment.service.facade.payment.zalopay.connect.io;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ZaloPayRefundRequest {

	@JsonProperty("m_refund_id")
	private String refundId;

	@JsonProperty("app_id")
	private int appId;

	@JsonProperty("zp_trans_id")
	private String transactionId;

	private long amount;

	private long timestamp;

	private String mac;

	private String description;

}
