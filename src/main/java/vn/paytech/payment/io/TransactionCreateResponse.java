package vn.paytech.payment.io;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import vn.paytech.payment.entity.Transaction;

@Getter
@Setter
@Data
public class TransactionCreateResponse {
	String status;
	String message;
    Transaction data;
}
