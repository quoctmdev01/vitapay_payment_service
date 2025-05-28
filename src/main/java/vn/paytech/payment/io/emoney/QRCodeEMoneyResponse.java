package vn.paytech.payment.io.emoney;

import java.util.Date;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.Getter;
import lombok.Setter;
import vn.paytech.payment.entity.Transaction;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class QRCodeEMoneyResponse extends BaseResponse {
	Partner partner;
	Account account;
	List<Resource> resources;
	Transaction transaction;
	Date operationExpiryDateTime;
	int operationExpiryTime;
}
