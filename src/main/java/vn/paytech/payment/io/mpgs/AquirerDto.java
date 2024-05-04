package vn.paytech.payment.io.mpgs;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonInclude(Include.NON_NULL)
public class AquirerDto {
	int batch;
	String date;
	String id;
	String settlementDate;
	String merchantId;
	String timeZone;
	String transactionId;
}
