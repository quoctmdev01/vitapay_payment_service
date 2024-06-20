package vn.paytech.payment.io.napas;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@JsonIgnoreProperties(ignoreUnknown = true)
@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
public class NapasAccount {

	private String issuerCode;
	private String accountName;
	private String accountNumber;

	@JsonInclude(Include.NON_NULL)
	private String identificationNumber;

	@JsonInclude(Include.NON_NULL)
	private String phoneNumber;

	@JsonInclude(Include.NON_NULL)
	private String ibUsername;

	@JsonInclude(Include.NON_NULL)
	private String email;

	@JsonInclude(Include.NON_NULL)
	private String taxCode;

	@JsonInclude(Include.NON_NULL)
	private String hardToken;

	@JsonInclude(Include.NON_NULL)
	private String customerCode;

}
