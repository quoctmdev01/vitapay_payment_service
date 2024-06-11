package vn.paytech.payment.service.facade.payment.zalopay.execute.io;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ZaloPayIpnData {

	@JsonProperty("app_id")
	private int appId;

	@JsonProperty("app_trans_id")
	private String appTransId;

	@JsonProperty("app_time")
	private Long appTime;

	@JsonProperty("app_user")
	private String appUser;

	private long amount;

	@JsonProperty("embed_data")
	private String embedData;

	private String item;

	@JsonProperty("zp_trans_id")
	private Long zpTransId;

	@JsonProperty("server_time")
	private Long serverTime;

	private Integer channel;

	@JsonProperty("merchant_user_id")
	private String merchantUserId;

	@JsonProperty("zp_user_id")
	private String zpUserId;

	@JsonProperty("user_fee_amount")
	private Integer userFeeAmount;

	@JsonProperty("discount_amount")
	private Integer discountAmount;

}
