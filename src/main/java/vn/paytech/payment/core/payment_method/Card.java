package vn.paytech.payment.core.payment_method;

import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Card {

	private String name;
	private String number;
	private String month;
	private String year;
	private String cvc;
	private String networks;
	private String tokenization;

}
