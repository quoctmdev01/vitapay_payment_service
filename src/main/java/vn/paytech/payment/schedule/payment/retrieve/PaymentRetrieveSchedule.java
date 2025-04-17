package vn.paytech.payment.schedule.payment.retrieve;

import java.util.Date;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

import lombok.RequiredArgsConstructor;
import vn.paytech.payment.common.JConstants.TransactionStatus;
import vn.paytech.payment.core.PaymentProcessManager;
import vn.paytech.payment.entity.Transaction;
import vn.paytech.payment.service.TransactionService;

@Configuration
@EnableScheduling
@RequiredArgsConstructor
public class PaymentRetrieveSchedule {

	private static final Logger logger = LoggerFactory.getLogger(PaymentRetrieveSchedule.class);

	protected final PaymentProcessManager paymentProcessManager;
	protected final TransactionService transactionService;

	@Value("${scheduling.payment-retrieve.max-attempt:5}")
	private int maxAttempt;

	@Scheduled(cron = "${scheduling.payment-retrieve.cron:-}")
	public void apply() {
		// @formatter:off
		logger.info("[SCHEDULED] Payment Retrieve : Max Attempt[{}]", maxAttempt);
		List<Transaction> transactions = transactionService.findRetryableTransactions(TransactionStatus.CREATED.name(), new Date(), maxAttempt);
		for (Transaction transaction : transactions) {
			try {
				paymentProcessManager.retrieve(transaction.getId());
			} catch (Exception e) {
				logger.error(e.getMessage(), e);
			}
		}
		// @formatter:on
	}

}
