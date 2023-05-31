package vn.paytech.provider.gateway.io.vitapay;

import lombok.Getter;

import lombok.Setter;

@Getter
@Setter
public class ApprovePaymentResponse {
	String status;
	String message;
	OrderVO data;
}
