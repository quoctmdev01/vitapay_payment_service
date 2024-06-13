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

	private String apptransid;
	private String checksum;
	private Integer appid;
	private Integer pmcid;
	private Long amount;
	private Long discountamount;
	private Integer status;
	private String bankcode;

}
