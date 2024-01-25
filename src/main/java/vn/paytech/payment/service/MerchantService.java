package vn.paytech.payment.service;

import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import vn.paytech.payment.common.JConstants.Status;
import vn.paytech.payment.entity.Merchant;
import vn.paytech.payment.repository.MerchantRepository;

@Service
public class MerchantService {

	@Autowired
	private MerchantRepository merchantRepository;
	
	public Optional<Merchant> findMerchant(Long id, String channel, Status status) {
		return merchantRepository.findMerchant(id, channel, status.name());
	}
	
}
