package vn.paytech.payment.service;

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
		int affectedRow = this.updateBalanceProc(- transaction.getAmount() - transaction.getFee(), transaction.getFromUserId(), transaction.getId());
		if(affectedRow < 1) {
			// ????
			throw new RestException(WalletCode.TRANSACTION_ERROR, "Lỗi khi xử lý giao dịch!");
		}
		// ghi có toUser: vitapay >> trả cho vitapay amount + fee
		affectedRow = this.updateBalanceProc(+ transaction.getAmount() + transaction.getFee(), transaction.getToUserId(), transaction.getId());
		if(affectedRow < 1) {
			// ???
			throw new RestException(WalletCode.TRANSACTION_ERROR, "Lỗi khi xử lý giao dịch!");
		}
	}
	
	@Deprecated
	@Transactional
	public void processRefundMoney(Transaction transaction) {
		int affectedRow = this.updateBalanceProc(- transaction.getAmount() - transaction.getFee(), transaction.getToUserId(), transaction.getId());
		if(affectedRow < 1) {
			// ????
			throw new RestException(WalletCode.TRANSACTION_ERROR, "Lỗi khi xử lý giao dịch!");
		}
		// ghi có toUser: vitapay >> trả cho vitapay amount + fee
		affectedRow = this.updateBalanceProc(+ transaction.getAmount() + transaction.getFee(), transaction.getFromUserId(), transaction.getId());
		if(affectedRow < 1) {
			// ???
			throw new RestException(WalletCode.TRANSACTION_ERROR, "Lỗi khi xử lý giao dịch!");
		}
	}
}
