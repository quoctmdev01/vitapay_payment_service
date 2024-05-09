package vn.paytech.payment.service.facade.payment.zalopay.retrieve;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import vn.paytech.payment.channel.CoreChannel;
import vn.paytech.payment.common.JConstants.PaymentStatus;
import vn.paytech.payment.entity.Invoice;
import vn.paytech.payment.entity.Order;
import vn.paytech.payment.entity.Payment;
import vn.paytech.payment.entity.Transaction;
import vn.paytech.payment.outbox.zalopay.ZaloPayPaymentOutboxData;
import vn.paytech.payment.service.ZaloPayPaymentOutboxEventService;
import vn.paytech.payment.service.facade.payment.DefaultPaymentProcessor;
import vn.paytech.payment.service.facade.payment.zalopay.connect.ZaloPayConnect;

@RequiredArgsConstructor
@Component
public class ZaloPayPaymentRetriever extends DefaultPaymentProcessor {

	private static final Logger logger = LoggerFactory.getLogger(ZaloPayPaymentRetriever.class);

	protected final ZaloPayConnect zaloPayConnect;
	protected final ZaloPayPaymentOutboxEventService zaloPayPaymentOutboxEventService;

	// ------------------- APPROVE -------------------

	public void retrieve(ZaloPayPaymentOutboxData outboxData) throws Exception {
		logger.info("[ZALOPAY] => RETRIEVE PAYMENT : {}", outboxData.getId());
		// @formatter:off - Define
		Order order = null;
		Payment payment = null;
		Transaction parentTransaction = null;
		CoreChannel coreChannel = null;
		List<Transaction> childTransactions = null;
		// @formatter:on

		// @formatter:off - Init
		payment = paymentService.findById(outboxData.getId());
		parentTransaction = transactionService.findById(payment.getId());
		childTransactions = transactionService.findByParentId(parentTransaction.getId());
		order = orderService.findById(payment.getOrderId());
		coreChannel = coreChannelFactory.createCoreChannel(order);
		coreChannel.setTransaction(parentTransaction);
		coreChannel.setPayment(payment);
		// @formatter:on

		switch (PaymentStatus.valueOf(payment.getStatus())) {
		case PENDING:
			zaloPayConnect.retrieve(payment);
			List<Invoice> invoices = executePayment(order, payment, parentTransaction, childTransactions);
			payBill(payment, invoices, coreChannel);
		case APPROVED:
			commandExecutorService.execute(doIpn(coreChannel));
		default:
			logger.info("Payment[{}] status [{}] -> Done.", payment.getId(), payment.getStatus());
		}
	}

}
