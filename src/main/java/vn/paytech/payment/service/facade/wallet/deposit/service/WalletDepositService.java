package vn.paytech.payment.service.facade.wallet.deposit.service;

import java.util.List;

import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JConstants.PaymentStatus;
import vn.paytech.payment.common.JConstants.Status;
import vn.paytech.payment.common.JConstants.TransactionStatus;
import vn.paytech.payment.entity.Payment;
import vn.paytech.payment.entity.Transaction;
import vn.paytech.payment.entity.User;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.service.CommandExecutorService;
import vn.paytech.payment.service.TransactionService;
import vn.paytech.payment.service.UserService;
import vn.paytech.payment.service.command.Command;
import vn.paytech.payment.service.command.NamedCommand;
import vn.paytech.payment.service.command.PaymentCommander;
import vn.paytech.payment.utils.AssertUtil;

@Service
@RequiredArgsConstructor
public class WalletDepositService {

	protected final TransactionService transactionService;
	protected final UserService userService;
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
			paymentCommander.doProcessMoney(transaction)
		);
		
		commandExecutorService.transactionalExecute(
			checkUserStatus(Long.valueOf(payment.getPayerId())),
			paymentCommander.doProcessMoney(childTransactions)
		);
		// @formatter:on
	}

	public void reject(Payment payment) {
		// @formatter:off
		AssertUtil.isTrue(payment.getStatus().equals(PaymentStatus.REQUIRE_AUTHORIZE.name()), "Trạng thái của Payment không hợp lệ");
		Transaction transaction;
		List<Transaction> childTransactions;
		
		transaction = transactionService.findById(payment.getId());
		childTransactions = transactionService.findByParentId(transaction.getId());
		
		AssertUtil.isTrue(transaction.getStatus().equals(TransactionStatus.PASSWORD.name()), "Trạng thái của Payment không hợp lệ");
		
		commandExecutorService.transactionalExecute(
			paymentCommander.doUpdatePaymentStatus(payment, PaymentStatus.FAILED),
			paymentCommander.doUpdateTransactionStatus(transaction, TransactionStatus.FAILED),
			paymentCommander.doUpdateTransactionStatus(childTransactions, TransactionStatus.FAILED)
		);
		// @formatter:on
	}

	protected NamedCommand<Void> checkUserStatus(Long userId) {
		// @formatter:off
		return Command.withName("Check User[" + userId + "] status.").command(() -> {
			User user = userService.findById(userId).orElseThrow(() -> new RestException(CommonCode.NOT_FOUND, "User not found."));
			AssertUtil.isTrue(user.getStatus().equals(Status.ACTIVE.name()), "Trạng thái User không hợp lệ.");
			return null;
		});
		// @formatter:on
	}
}
