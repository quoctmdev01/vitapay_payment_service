package vn.paytech.provider.gateway.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import vn.paytech.provider.gateway.entity.Wallet;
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
}
