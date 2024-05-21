package vn.paytech.payment.io.napas;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@JsonIgnoreProperties(ignoreUnknown = true)
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class NapasProvider {

	@JsonInclude(JsonInclude.Include.NON_NULL)
	private NapasCard card;

	@JsonInclude(JsonInclude.Include.NON_NULL)
	private NapasAccount account;

}
