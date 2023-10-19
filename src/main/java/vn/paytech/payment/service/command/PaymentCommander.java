package vn.paytech.payment.service.command;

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
	public NamedCommand doProcessMoney(Transaction transaction) {
		return new NamedCommand("Process Money Transaction[" + transaction.getId() + "]", () -> {
			walletService.processMoney(transaction);
			updateTransactionStatus(transaction, TransactionStatus.APPROVED);
		});
	}

	/**
	 * Process money transactions, set status -> APPROVED và update date
	 */
	public NamedCommand doProcessMoney(List<Transaction> transactions) {
		return new NamedCommand("Process Money " + transactions.size() + " Transactions", () -> {
			for (Transaction transaction : transactions) {
				walletService.processMoney(transaction);
				updateTransactionStatus(transaction, TransactionStatus.APPROVED);
			}
		});
	}
	
	/**
	 * Refund transaction
	 */
	@SuppressWarnings("deprecation")
	@Deprecated
	public NamedCommand doRefundTransaction(Transaction transaction) throws Exception {
		return new NamedCommand("Process Refund Transaction[" + transaction.getId() + "]", () -> {
			AssertUtil.isTrue(
				TransactionStatus.valueOf(transaction.getStatus()) == TransactionStatus.APPROVED,
				TransactionCode.TRANSACTION_STATUS_INVALID, 
				"Trạng thái giao dịch không hợp lệ để hủy."
			);
			walletService.processRefundMoney(transaction);
			updateTransactionStatus(transaction, TransactionStatus.REFUNDED);
		});
	}

	/**
	 * (Only) Persist payment vào database
	 */
	public NamedCommand doPersistPayment(Payment payment) {
		return new NamedCommand("Persist payment", () -> {
			paymentService.save(payment);
		});
	}

	/**
	 * (Only) Persist transaction vào database
	 */
	public NamedCommand doPersistTransaction(Transaction transaction) {
		return new NamedCommand("Persist transaction", () -> {
			transactionService.save(transaction);
		});
	}

	/**
	 * (Only) Persist transactions vào database
	 */
	public NamedCommand doPersistTransaction(List<Transaction> transactions) {
		return new NamedCommand("Persist " + transactions.size() + " transaction", () -> {
			for (Transaction transaction : transactions) {
				transactionService.save(transaction);
			}
		});
	}

	// @formatter:off
	public NamedCommand doUpdatePaymentStatus(Payment payment, PaymentStatus status) {
		return new NamedCommand("Update Payment[" + payment.getId() + "] status -> " + status.name(), () -> {
			payment.setUpdateDate(new Date());
			if (paymentService.updatePaymentStatus(payment.getId(), status, PaymentStatus.valueOf(payment.getStatus()), payment.getUpdateDate()) != 1) {
				logger.error("Update payment status failed. Id : {}, Current Status : {}, Incoming Status : {}", payment.getId(), payment.getStatus(), status.name());
				throw new RestException(PaymentCode.PAYMENT_UPDATE_STATUS_FAILED);
			}
			payment.setStatus(status);
		});
	}
	// @formatter:on

	public NamedCommand doUpdateTransactionStatus(Transaction transaction, TransactionStatus status) {
		return new NamedCommand("Update Transaction[" + transaction.getId() + "] status -> " + status.name(), () -> {
			updateTransactionStatus(transaction, status);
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
