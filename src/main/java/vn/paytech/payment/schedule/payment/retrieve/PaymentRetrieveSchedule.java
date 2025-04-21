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
import vn.paytech.payment.common.JCode.TransactionCode;
import vn.paytech.payment.common.JConstants.TransactionStatus;
import vn.paytech.payment.core.PaymentProcessManager;
import vn.paytech.payment.entity.Transaction;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.service.TransactionService;
import vn.paytech.payment.service.command.Commands;
import vn.paytech.payment.service.command.NamedCommand;
import vn.paytech.payment.service.command.executor.service.CommandExecutorService;

@Configuration
@EnableScheduling
@RequiredArgsConstructor
public class PaymentRetrieveSchedule {

	private static final Logger logger = LoggerFactory.getLogger(PaymentRetrieveSchedule.class);

	protected final PaymentProcessManager paymentProcessManager;
	protected final TransactionService transactionService;
	protected final CommandExecutorService commandExecutorService;

	@Value("${scheduling.payment-retrieve.max-attempt:5}")
	private int maxAttempt;

	@Scheduled(cron = "${scheduling.payment-retrieve.cron:-}")
	public void apply() {
		// @formatter:off
		logger.info("[SCHEDULED] Payment Retrieve : Max Attempt[{}]", maxAttempt);
		List<Transaction> transactions = transactionService.findRetryableTransactions(TransactionStatus.CREATED.name(), new Date(), maxAttempt);
		for (Transaction transaction : transactions) {
			try {
				commandExecutorService.transactional().execute(doUpdateReload(transaction, new Date()));
				paymentProcessManager.retrieve(transaction.getId());
			} catch (Exception e) {
				logger.error(e.getMessage(), e);
			}
		}
		// @formatter:on
	}

	protected NamedCommand<Void> doUpdateReload(Transaction transaction, Date time) {
		// @formatter:off
		return Commands.withName("Do Update Transaction[" + transaction.getId() + "] Reload").command(() -> {
			int rs = transactionService.updateReload(transaction.getId(), time, transaction.getReloadCount() + 1, transaction.getReloadCount());
			if (rs != 1) {
				logger.error("Update transaction reload failed. Id : {}, Current reload : {}, Incoming reload : {}, Result : {}", transaction.getId(), transaction.getReloadCount(), transaction.getReloadCount() + 1, rs);
				throw new RestException(TransactionCode.TRANSACTION_UPDATE_STATUS_FAILED);
			}
			transaction.setReloadCount(transaction.getReloadCount() + 1);
			transaction.setReloadTime(time);
			return null;
		});
		// @formatter:on
	}

}
