package vn.paytech.payment.core.handler.card.international.fptpay.connect.io.init_payment.common;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class FptPayCard {

	@JsonProperty("number")
	private String number;
	
	@JsonProperty("holder_name")
	private String holderName;

	@JsonProperty("month")
	private String month;

	@JsonProperty("year")
	private String year;

	@JsonProperty("cvv")
	private String cvv;

}
