package vn.paytech.payment.service;

import java.util.Optional;

import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import vn.paytech.payment.entity.Bank;
import vn.paytech.payment.repository.BankRepository;

@Service
@RequiredArgsConstructor
public class BankService {

	protected final BankRepository bankRepository;

	public Optional<Bank> findBank(String code) {
		return bankRepository.findBank(code);
	}

}
