package vn.paytech.payment.service.facade.payment.zalopay.connect.io;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ZaloPayRetrieveRefundRequest {

	@JsonProperty("app_id")
	private int appId;

	@JsonProperty("m_refund_id")
	private String refundId;

	private long timestamp;

	private String mac;

}
