package vn.paytech.payment.service.commander;

import java.util.Date;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import vn.paytech.payment.common.JCode.PaymentCode;
import vn.paytech.payment.common.JCode.TransactionCode;
import vn.paytech.payment.common.JConstants.PaymentStatus;
import vn.paytech.payment.common.JConstants.TransactionStatus;
import vn.paytech.payment.entity.Payment;
import vn.paytech.payment.entity.Transaction;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.service.PaymentService;
import vn.paytech.payment.service.TransactionService;
import vn.paytech.payment.service.WalletService;
import vn.paytech.payment.service.command.Commands;
import vn.paytech.payment.service.command.NamedCommand;
import vn.paytech.payment.utils.AssertUtil;

@Service
public class PaymentCommander {

	private static final Logger logger = LoggerFactory.getLogger(PaymentCommander.class);

	@Autowired
	private WalletService walletService;

	@Autowired
	private PaymentService paymentService;

	@Autowired
	private TransactionService transactionService;

	/**
	 * Process money transaction, status -> APPROVED
	 */
	public NamedCommand<Void> doProcessMoney(Transaction transaction) {
		return Commands.withName(() -> "Process Money Transaction[" + transaction.getId() + "]").command(() -> {
			walletService.processMoney(transaction);
			updateTransactionStatus(transaction, TransactionStatus.APPROVED);
			return null;
		});
	}

	/**
	 * Process money transactions, set status -> APPROVED và update date
	 */
	public NamedCommand<Void> doProcessMoney(List<Transaction> transactions) {
		return Commands.withName(() -> "Process Money " + transactions.size() + " Transactions").command(() -> {
			for (Transaction transaction : transactions) {
				walletService.processMoney(transaction);
				updateTransactionStatus(transaction, TransactionStatus.APPROVED);
			}
			return null;
		});
	}

	/**
	 * Refund transaction
	 */
	public NamedCommand<Void> doRefund(Transaction transaction) {
		// @formatter:off
		return Commands.withName(() -> "Process Refund Transaction[" + transaction.getId() + "]").command(() -> {
			AssertUtil.isTrue(TransactionStatus.valueOf(transaction.getStatus()) == TransactionStatus.APPROVED, TransactionCode.TRANSACTION_STATUS_INVALID, "Trạng thái giao dịch không hợp lệ để hủy.");
			walletService.processRefundMoney(transaction);
			updateTransactionStatus(transaction, TransactionStatus.REFUNDED);
			return null;
		});
		// @formatter:on
	}

	/**
	 * (Only) Persist payment vào database
	 */
	public NamedCommand<Void> doPersist(Payment payment) {
		return Commands.withName(() -> "Persist Payment").command(() -> {
			paymentService.save(payment);
			return null;
		});
	}

	/**
	 * (Only) Persist transaction vào database
	 */
	public NamedCommand<Void> doPersist(Transaction transaction) {
		return Commands.withName(() -> "Persist transaction").command(() -> {
			transactionService.save(transaction);
			return null;
		});
	}

	/**
	 * (Only) Persist transactions vào database
	 */
	public NamedCommand<Void> doPersist(List<Transaction> transactions) {
		return Commands.withName(() -> "Persist " + transactions.size() + " transaction").command(() -> {
			for (Transaction transaction : transactions) {
				transactionService.save(transaction);
			}
			return null;
		});
	}

	// @formatter:off
	public NamedCommand<Void> doUpdatePaymentStatus(Payment payment, PaymentStatus status) {
		return Commands.withName(() -> "Update Payment[" + payment.getId() + "] status -> " + status.name()).command(() -> {
			payment.setUpdateDate(new Date());
			if (paymentService.updatePaymentStatus(payment.getId(), status, PaymentStatus.valueOf(payment.getStatus()), payment.getUpdateDate()) != 1) {
				logger.error("Update payment status failed. Id : {}, Current Status : {}, Incoming Status : {}", payment.getId(), payment.getStatus(), status.name());
				throw new RestException(PaymentCode.PAYMENT_UPDATE_STATUS_FAILED);
			}
			payment.setStatus(status);
			return null;
		});
	}
	// @formatter:on

	public NamedCommand<Void> doUpdateTransactionStatus(Transaction transaction, TransactionStatus status) {
		return Commands.withName(() -> "Update Transaction[" + transaction.getId() + "] status -> " + status.name()).command(() -> {
			updateTransactionStatus(transaction, status);
			return null;
		});
	}
	
	public NamedCommand<Void> doUpdateTransactionStatus(List<Transaction> transactions, TransactionStatus status) {
		return Commands.withName("Update Transaction Size[" + transactions.size() + "] status -> " + status.name()).command(() -> {
			for (Transaction transaction : transactions) {
				updateTransactionStatus(transaction, status);
			}
			return null;
		});
	}
	
	// @formatter:off
	private void updateTransactionStatus(Transaction transaction, TransactionStatus status) {
		transaction.setUpdateDate(new Date());
		if (transactionService.updateTransactionStatus(transaction.getId(), status, TransactionStatus.valueOf(transaction.getStatus()), transaction.getUpdateDate()) != 1) {
			logger.error("Update transaction status failed. Id : {}, Current Status : {}, Incoming Status : {}", transaction.getId(), transaction.getStatus(), status.name());
			throw new RestException(TransactionCode.TRANSACTION_UPDATE_STATUS_FAILED);
		}
		transaction.setStatus(status);
	}
	// @formatter:on

}
