package vn.paytech.payment.service;

import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import vn.paytech.payment.common.ChannelConstants.AuthenticatedChannel;
import vn.paytech.payment.common.JConstants.Status;
import vn.paytech.payment.entity.MerchantCredential;
import vn.paytech.payment.repository.MerchantCredentialRepository;

@Service
public class MerchantCredentialService {

	@Autowired
	private MerchantCredentialRepository merchantCredentialRepository;
	
	public Optional<MerchantCredential> findMerchantCredential(AuthenticatedChannel channel, Status status) {
		return merchantCredentialRepository.findMerchantCredential(channel.name(), status.name());
	}
	
	
}
