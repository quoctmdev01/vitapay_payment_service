package vn.paytech.payment.io.attempt;

import javax.validation.constraints.NotNull;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import vn.paytech.payment.core.payment_method.PaymentMethod;
import vn.paytech.payment.core.payment_option.PaymentOption;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentAttemptRequest {

	@NotNull
	@JsonInclude(JsonInclude.Include.NON_NULL)
	@JsonProperty("payment_method")
	private PaymentMethod paymentMethod;

	@JsonInclude(JsonInclude.Include.NON_NULL)
	@JsonProperty("payment_option")
	private PaymentOption paymentOption;

}
