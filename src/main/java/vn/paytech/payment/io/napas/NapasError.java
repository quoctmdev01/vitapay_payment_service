package vn.paytech.payment.io.napas;

import lombok.NoArgsConstructor;

import lombok.AllArgsConstructor;

import lombok.Data;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class NapasError {

	private String cause;
	private String explanation;
	private String validationType;
	private String supportCode;

}