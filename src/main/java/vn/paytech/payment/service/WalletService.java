package vn.paytech.payment.service;

import java.util.Optional;

import javax.transaction.Transactional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import vn.paytech.payment.common.JCode.WalletCode;
import vn.paytech.payment.entity.Transaction;
import vn.paytech.payment.entity.Wallet;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.repository.WalletRepository;

@Service
public class WalletService {
	@Autowired
	WalletRepository walletRepository;

	public Wallet getById(Long id) {
		return walletRepository.getById(id);
	}

	public int updateBalanceProc(Long total, Long walletId, String transactionId) {
		return walletRepository.updateBalanceProc(total, walletId, transactionId);
	}

	@Transactional
	public void processMoney(Transaction transaction) {
		// @formatter:off
		long amount = Math.max(transaction.getAmount() + Optional.ofNullable(transaction.getFee()).orElse(0l) - Optional.ofNullable(transaction.getDiscount()).orElse(0l), 0);
		int affectedRow = this.updateBalanceProc(-amount, transaction.getFromUserId(), transaction.getId());
		if (affectedRow < 1) {
			throw new RestException(WalletCode.TRANSACTION_ERROR, "Lỗi khi xử lý giao dịch!");
		}
		affectedRow = this.updateBalanceProc(amount, transaction.getToUserId(), transaction.getId());
		if (affectedRow < 1) {
			throw new RestException(WalletCode.TRANSACTION_ERROR, "Lỗi khi xử lý giao dịch!");
		}
		// @formatter:on
	}

	@Deprecated
	@Transactional
	public void processRefundMoney(Transaction transaction) {
		// @formatter:off
		long amount = Math.max(transaction.getAmount() + Optional.ofNullable(transaction.getFee()).orElse(0l) - Optional.ofNullable(transaction.getDiscount()).orElse(0l), 0);
		int affectedRow = this.updateBalanceProc(-amount, transaction.getToUserId(), transaction.getId());
		if (affectedRow < 1) {
			throw new RestException(WalletCode.TRANSACTION_ERROR, "Lỗi khi xử lý giao dịch!");
		}
		affectedRow = this.updateBalanceProc(amount, transaction.getFromUserId(), transaction.getId());
		if (affectedRow < 1) {
			throw new RestException(WalletCode.TRANSACTION_ERROR, "Lỗi khi xử lý giao dịch!");
		}
		// @formatter:on
	}
}
