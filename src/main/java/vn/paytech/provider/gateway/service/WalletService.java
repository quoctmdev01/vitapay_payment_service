package vn.paytech.provider.gateway.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import vn.paytech.provider.gateway.common.JCode.WalletCode;
import vn.paytech.provider.gateway.entity.Transaction;
import vn.paytech.provider.gateway.entity.Wallet;
import vn.paytech.provider.gateway.exception.RestException;
import vn.paytech.provider.gateway.repository.WalletRepository;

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
	
	public void processMoney(Transaction transaction) {
		int affectedRow = this.updateBalanceProc(- transaction.getAmount() - transaction.getFee(), transaction.getFromUserId(), transaction.getId());
		if(affectedRow < 1) {
			// ????
			throw new RestException(WalletCode.TRANSACTION_ERROR.code, "Lỗi khi xử lý giao dịch!");
		}
		// ghi có toUser: vitapay >> trả cho vitapay amount + fee
		affectedRow = this.updateBalanceProc(+ transaction.getAmount() + transaction.getFee(), transaction.getToUserId(), transaction.getId());
		if(affectedRow < 1) {
			// ???
			throw new RestException(WalletCode.TRANSACTION_ERROR.code, "Lỗi khi xử lý giao dịch!");
		}
	}
}
