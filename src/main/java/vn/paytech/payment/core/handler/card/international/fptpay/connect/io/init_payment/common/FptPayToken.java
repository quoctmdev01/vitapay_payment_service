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
public class FptPayToken {

	@JsonProperty("value")
	private String value;

	@JsonProperty("transaction_type")
	private String transactionType;
	
	@JsonProperty("card_id")
	private String cardId;

	@JsonProperty("card_brand")
	private String cardBrand;

	@JsonProperty("card_bin")
	private String cardBin;

	@JsonProperty("card_suffix")
	private String cardSuffix;

}
