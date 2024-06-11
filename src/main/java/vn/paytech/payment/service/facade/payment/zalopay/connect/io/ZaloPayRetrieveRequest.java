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
public class ZaloPayRetrieveRequest {

	@JsonProperty("app_id")
	private int appId;

	@JsonProperty("app_trans_id")
	private String appTransId;

	@JsonProperty("mac")
	private String mac;

}
