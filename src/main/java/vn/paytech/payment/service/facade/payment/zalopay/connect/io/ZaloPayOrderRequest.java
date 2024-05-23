package vn.paytech.payment.service.facade.payment.zalopay.connect.io;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ZaloPayOrderRequest {

	@JsonProperty("app_id")
	private int appId;

	@JsonProperty("app_user")
	private String appUser;

	@JsonProperty("app_time")
	private long appTime;

	@JsonProperty("expire_duration_seconds")
	private long expireDurationSeconds;

	private long amount;

	@JsonProperty("app_trans_id")
	private String appTransId;

	@JsonProperty("bank_code")
	private String bankCode;

	@JsonProperty("embed_data")
	private String embedData;

	private String item;
	
	@JsonProperty("sub_app_id")
	private String subAppId;

	@JsonProperty("callback_url")
	private String callbackUrl;

	private String description;

	private String mac;

}
