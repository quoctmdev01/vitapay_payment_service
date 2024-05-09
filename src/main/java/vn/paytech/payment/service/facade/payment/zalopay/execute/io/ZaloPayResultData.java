package vn.paytech.payment.service.facade.payment.zalopay.execute.io;

import javax.validation.constraints.NotBlank;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ZaloPayResultData {

	@NotBlank
	private String id;

	@NotBlank
	private String apptransid;

	@NotBlank
	private String checksum;

	private int appid;
	private int pmcid;
	private long amount;
	private long discountamount;
	private int status;
	private String bankcode;

}
