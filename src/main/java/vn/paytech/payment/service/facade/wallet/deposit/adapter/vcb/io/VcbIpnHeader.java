package vn.paytech.payment.service.facade.wallet.deposit.adapter.vcb.io;

import javax.validation.constraints.NotBlank;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class VcbIpnHeader {
	
	@JsonProperty("request_id")
	@NotBlank(message = "header.request_id must not be blank")
	private String requestId;
	
	@JsonProperty("request_time")
	@NotBlank(message = "header.request_time must not be blank")
	private String requestTime;
	
}