package vn.paytech.payment.security.channel;

import java.security.PrivateKey;
import java.security.PublicKey;

import javax.annotation.PostConstruct;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.JConstants.Status;
import vn.paytech.payment.entity.MerchantCredential;
import vn.paytech.payment.exception.RestException;
import vn.paytech.payment.service.MerchantCredentialService;
import vn.paytech.payment.utils.DigestUtils;

/**
 * Load credentials từ database với channel
 */
@Component
public abstract class CommonChannelAuthenticator extends DefaultChannelAuthenticator {

	@Autowired
	protected MerchantCredentialService credentialService;

	protected PublicKey publicKey;
	protected PrivateKey privateKey;
	protected String secretKey;
	protected PublicKey merchantPublicKey;

	@PostConstruct
	protected void loadCredential() throws Exception {
		// @formatter:off
		MerchantCredential credential = credentialService.findMerchantCredential(getChannel(), Status.ACTIVE)
				.orElseThrow(() -> new RestException(CommonCode.NOT_FOUND,
						"Không tìm thấy MerchantCredential với channel : " + getChannel().name()));
		this.secretKey = credential.getSecretKey();
		this.publicKey = StringUtils.hasText(credential.getPublicKey()) ? DigestUtils.getPublicKey(credential.getPublicKey()) : null;
		this.privateKey = StringUtils.hasText(credential.getPrivateKey()) ? DigestUtils.getPrivateKey(credential.getPrivateKey()) : null;
		this.merchantPublicKey = StringUtils.hasText(credential.getMerchantPublicKey()) ? DigestUtils.getPublicKey(credential.getMerchantPublicKey()) : null;
		// @formatter:on
	}

	@Override
	protected String getSecretKey() {
		return secretKey;
	}

	@Override
	protected PublicKey getPublicKey() {
		return publicKey;
	}

	@Override
	protected PrivateKey getPrivateKey() {
		return privateKey;
	}

	@Override
	protected PublicKey getMerchantPublicKey() {
		return merchantPublicKey;
	}

}
