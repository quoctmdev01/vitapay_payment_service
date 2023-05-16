package vn.paytech.provider.gateway.io;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TransactionRequest {
	private String id;
	private Long fromUserId;
	private Long toUserId;
	private Long amount;
	private Long fee;
	protected String bankCode;
	protected String verifyCode;
	private String content;
}
