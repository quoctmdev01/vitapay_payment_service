package vn.paytech.payment.service.facade.payment.napas.execute.io;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import vn.paytech.payment.channel.CoreChannel;
import vn.paytech.payment.entity.NapasPayment;
import vn.paytech.payment.entity.Order;
import vn.paytech.payment.entity.Payment;
import vn.paytech.payment.entity.Transaction;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NapasExecuteData {

	private Order order;
	private Transaction parentTransaction;
	private Transaction merchantFeeTransaction;
	private Payment payment;
	private NapasPayment napasPayment;
	private CoreChannel coreChannel;

}
