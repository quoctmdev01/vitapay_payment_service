package vn.paytech.payment.service.facade.wallet.deposit.service;

import java.util.List;

import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import vn.paytech.payment.common.JConstants.PaymentStatus;
import vn.paytech.payment.common.JConstants.TransactionStatus;
import vn.paytech.payment.entity.Payment;
import vn.paytech.payment.entity.Transaction;
import vn.paytech.payment.service.CommandExecutorService;
import vn.paytech.payment.service.TransactionService;
import vn.paytech.payment.service.command.PaymentCommander;
import vn.paytech.payment.utils.AssertUtil;

@Service
@RequiredArgsConstructor
public class WalletDepositService {

	protected final TransactionService transactionService;
	protected final CommandExecutorService commandExecutorService;
	protected final PaymentCommander paymentCommander;

	public void deposit(Payment payment) {
		// @formatter:off
		AssertUtil.isTrue(payment.getStatus().equals(PaymentStatus.REQUIRE_AUTHORIZE.name()), "Trạng thái của Payment không hợp lệ");
		
		Transaction transaction;
		List<Transaction> childTransactions;

		transaction = transactionService.findById(payment.getId());
		childTransactions = transactionService.findByParentId(transaction.getId());
		
		AssertUtil.isTrue(transaction.getStatus().equals(TransactionStatus.PASSWORD.name()), "Trạng thái của Payment không hợp lệ");

		commandExecutorService.transactionalExecute(
			paymentCommander.doUpdatePaymentStatus(payment, PaymentStatus.APPROVED),
			paymentCommander.doPersistPayment(payment),
			paymentCommander.doProcessMoney(transaction),
			paymentCommander.doProcessMoney(childTransactions)
		);
		// @formatter:on
	}
	
	public void reject(Payment payment) {
		// @formatter:off
		AssertUtil.isTrue(payment.getStatus().equals(PaymentStatus.REQUIRE_AUTHORIZE.name()), "Trạng thái của Payment không hợp lệ");
		Transaction transaction;
		transaction = transactionService.findById(payment.getId());
		
		AssertUtil.isTrue(transaction.getStatus().equals(TransactionStatus.PASSWORD.name()), "Trạng thái của Payment không hợp lệ");
		
		commandExecutorService.transactionalExecute(
			paymentCommander.doUpdatePaymentStatus(payment, PaymentStatus.FAILED),
			paymentCommander.doUpdateTransactionStatus(transaction, TransactionStatus.FAILED)
		);
		// @formatter:on
	}

}

