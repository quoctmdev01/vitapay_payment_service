package vn.paytech.payment.security.impl;

import java.security.PrivateKey;
import java.security.PublicKey;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.StringUtils;

import lombok.SneakyThrows;
import vn.paytech.payment.entity.Merchant;
import vn.paytech.payment.utils.DigestUtils;

public class CommonChannelAuthenticator extends DefaultChannelAuthenticator {

	private static final Logger logger = LoggerFactory.getLogger(CommonChannelAuthenticator.class);

	protected PublicKey publicKey;
	protected PrivateKey privateKey;
	protected String secretKey;
	protected PublicKey merchantPublicKey;
	protected PrivateKey merchantPrivateKey;

	public CommonChannelAuthenticator(Merchant merchant) {
		super();
		loadCredential(merchant);
	}

	@SneakyThrows
	protected void loadCredential(Merchant merchant) {
		// @formatter:off
		try {
			this.secretKey = merchant.getSecretKey();
			this.publicKey = Optional.ofNullable(merchant.getPublicKey()).filter(StringUtils::hasText).map(DigestUtils::getPublicKey).get();
			this.privateKey = Optional.ofNullable(merchant.getPrivateKey()).filter(StringUtils::hasText).map(DigestUtils::getPrivateKey).get();
			this.merchantPublicKey = Optional.ofNullable(merchant.getMerchantPublicKey()).filter(StringUtils::hasText).map(DigestUtils::getPublicKey).get();
			this.merchantPrivateKey = Optional.ofNullable(merchant.getMerchantPrivateKey()).filter(StringUtils::hasText).map(DigestUtils::getPrivateKey).get();
		} catch (Exception e) {
			logger.error("[INIT FAILURE] Có lỗi xảy ra khi tạo authenticator channel : {}", merchant.getChannel()); 
			throw e;
		}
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

	@Override
	protected PrivateKey getMerchantPrivateKey() {
		return merchantPrivateKey;
	}

}
