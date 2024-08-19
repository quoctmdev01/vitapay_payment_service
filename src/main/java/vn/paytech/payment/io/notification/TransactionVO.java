package vn.paytech.payment.io.notification;

import java.util.Date;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransactionVO {

	protected String id;
	private Long fromUserId;
	private Long toUserId;
	protected String bankCode;
	protected Long amount;
	protected Long fee;
	protected Long discount2;
	protected Date createDate;

}
