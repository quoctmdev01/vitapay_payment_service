package vn.paytech.payment.service.facade.wallet.deposit.service;

import java.util.List;
import java.util.Optional;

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
import vn.paytech.payment.io.notification.BalanceChangeAction;
import vn.paytech.payment.io.notification.TransactionVO;
import vn.paytech.payment.service.NotificationService;
import vn.paytech.payment.service.TransactionService;
import vn.paytech.payment.service.UserService;
import vn.paytech.payment.service.command.Commands;
import vn.paytech.payment.service.command.NamedCommand;
import vn.paytech.payment.service.command.executor.service.CommandExecutorService;
import vn.paytech.payment.service.commander.PaymentCommander;
import vn.paytech.payment.utils.AssertUtil;

@Service
@RequiredArgsConstructor
public class WalletDepositService {

	protected final TransactionService transactionService;
	protected final UserService userService;
	protected final NotificationService notificationService;
	protected final CommandExecutorService commandExecutorService;
	protected final PaymentCommander paymentCommander;

	public void deposit(Payment payment) {
		// @formatter:off
		AssertUtil.isTrue(payment.getStatus().equals(PaymentStatus.REQUIRE_AUTHORIZE.name()), "Trạng thái của Payment không hợp lệ");
		Transaction transaction;
		Transaction childTransaction;
		
		transaction = transactionService.findById(payment.getId());
		childTransaction = Optional.of(transaction.getId())
			.map(transactionService::findByParentId)
			.filter(lst -> lst.size() == 1)
			.map(lst -> lst.get(0))
			.orElseThrow(() -> new RestException(CommonCode.SYSTEM_ERROR, "Không tìm thấy giao dịch nạp tiền"));
		
		AssertUtil.isTrue(transaction.getStatus().equals(TransactionStatus.PASSWORD.name()), "Trạng thái của Payment không hợp lệ");

		commandExecutorService.transactional().execute(
			paymentCommander.doUpdatePaymentStatus(payment, PaymentStatus.APPROVED),
			paymentCommander.doPersist(payment),
			paymentCommander.doProcessMoney(transaction)
		);
		
		commandExecutorService.transactional().execute(
			checkUserStatus(Long.valueOf(payment.getPayerId())),
			paymentCommander.doProcessMoney(childTransaction),
			Commands.withName("Push Notify").command(() -> {
				notificationService.publishBalanceChangeNotify(
					BalanceChangeAction.DEPOSIT_FROM_USER, 
					TransactionVO.builder()
						.id(childTransaction.getId())
						.fromUserId(childTransaction.getFromUserId())
						.toUserId(childTransaction.getToUserId())
						.bankCode(payment.getBankCode())
						.amount(childTransaction.getAmount())
						.fee(Optional.ofNullable(childTransaction.getFee()).orElse(0l))
						.discount2(Optional.ofNullable(childTransaction.getDiscount()).orElse(0l))
						.createDate(childTransaction.getCreateDate())
						.build(), 
					childTransaction.getAmount()
				);
				return null;
			})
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
		
		commandExecutorService.transactional().execute(
			paymentCommander.doUpdatePaymentStatus(payment, PaymentStatus.FAILED),
			paymentCommander.doPersist(payment),
			paymentCommander.doUpdateTransactionStatus(transaction, TransactionStatus.FAILED),
			paymentCommander.doUpdateTransactionStatus(childTransactions, TransactionStatus.FAILED)
		);
		// @formatter:on
	}

	protected NamedCommand<Void> checkUserStatus(Long userId) {
		// @formatter:off
		return Commands.withName("Check User[" + userId + "] status.").command(() -> {
			User user = userService.findById(userId).orElseThrow(() -> new RestException(CommonCode.NOT_FOUND, "User not found."));
			AssertUtil.isTrue(user.getStatus().equals(Status.ACTIVE.name()), "Trạng thái User không hợp lệ.");
			return null;
		});
		// @formatter:on
	}
}
