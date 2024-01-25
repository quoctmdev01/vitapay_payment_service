package vn.paytech.payment.io.napas;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import lombok.Data;

@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class NapasOrder {
	private String id;
	private Long amount;
	private String currency;
	private String reference;
	private String creationTime;
}
