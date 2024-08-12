package vn.paytech.payment.service;

import java.util.Optional;

import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import vn.paytech.payment.entity.BankMessage;
import vn.paytech.payment.repository.BankMessageRepository;

@Service
@RequiredArgsConstructor
public class BankMessageService {

	protected final BankMessageRepository bankMessageRepository;

	public Optional<BankMessage> findBank(String bankCode, String bankResponseCode, String status) {
		return bankMessageRepository.findBankMessage(bankCode, bankResponseCode, status);
	}

}
