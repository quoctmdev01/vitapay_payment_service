package vn.paytech.payment.service;

import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import vn.paytech.payment.common.JConstants;
import vn.paytech.payment.entity.BankMessage;
import vn.paytech.payment.repository.BankMessageRepository;

@Service
public class BankMessageService {

	@Autowired
	private BankMessageRepository bankMessageRepository;

	public Optional<BankMessage> getBankMessage(String bankCode, String bankResponseCode) {
		return bankMessageRepository.findByBankCodeAndBankResponseCodeAndStatus(bankCode, bankResponseCode,
				JConstants.Status.ACTIVE.name());
	}

	public Optional<BankMessage> findBank(String bankCode, String bankResponseCode, String status) {
		return bankMessageRepository.findBankMessage(bankCode, bankResponseCode, status);
	}

}
