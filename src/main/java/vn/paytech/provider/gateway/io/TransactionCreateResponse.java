package vn.paytech.provider.gateway.io;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import vn.paytech.provider.gateway.entity.Transaction;

@Getter
@Setter
@Data
public class TransactionCreateResponse {
	String status;
	String message;
    Transaction data;
}
