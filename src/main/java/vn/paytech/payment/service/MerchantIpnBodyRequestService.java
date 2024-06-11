package vn.paytech.payment.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import vn.paytech.payment.entity.Merchant;
import vn.paytech.payment.entity.MerchantIpnBodyRequestConfig;
import vn.paytech.payment.repository.MerchantIpnBodyRequestConfigRepository;

@Service
public class MerchantIpnBodyRequestService {

	@Autowired
	private MerchantIpnBodyRequestConfigRepository repository;

	public List<MerchantIpnBodyRequestConfig> findMerchantIpnBodyRequestConfig(Merchant merchant, String status) {
		return repository.findMerchantIpnBodyRequestConfig(merchant, status);
	}

}
