package vn.paytech.payment.security.impl;

import java.security.PrivateKey;
import java.security.PublicKey;

import org.springframework.util.StringUtils;

import lombok.SneakyThrows;
import vn.paytech.payment.entity.Merchant;
import vn.paytech.payment.utils.DigestUtils;

public class CommonChannelAuthenticator extends DefaultChannelAuthenticator {

	protected PublicKey publicKey;
	protected PrivateKey privateKey;
	protected String secretKey;
	protected PublicKey merchantPublicKey;

	public CommonChannelAuthenticator(Merchant merchant) {
		super();
		loadCredential(merchant);
	}

	@SneakyThrows
	protected void loadCredential(Merchant merchant) {
		// @formatter:off
		this.secretKey = merchant.getSecretKey();
		this.publicKey = StringUtils.hasText(merchant.getPublicKey()) ? DigestUtils.getPublicKey(merchant.getPublicKey()) : null;
		this.privateKey = StringUtils.hasText(merchant.getPrivateKey()) ? DigestUtils.getPrivateKey(merchant.getPrivateKey()) : null;
		this.merchantPublicKey = StringUtils.hasText(merchant.getMerchantPublicKey()) ? DigestUtils.getPublicKey(merchant.getMerchantPublicKey()) : null;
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
