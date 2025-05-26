package vn.paytech.payment.service.facade.wallet.deposit.adapter.vcb.io;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class VcbIpnRequest {

	@Valid
	@NotNull(message = "header must not be null")
	private VcbIpnHeader header;

	@Valid
	@NotNull(message = "payload must not be null")
	private VcbIpnPayload payload;

	@NotBlank(message = "signature must not be null")
	private String signature;

}