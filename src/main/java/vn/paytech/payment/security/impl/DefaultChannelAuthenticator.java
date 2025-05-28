package vn.paytech.payment.security.impl;

import java.nio.charset.StandardCharsets;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.util.Base64;

import javax.crypto.Cipher;

import org.apache.commons.codec.digest.DigestUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import lombok.SneakyThrows;
import vn.paytech.payment.security.ChannelAuthenticator;

/**
 * Verify & Generate Signature : SHA256withRSA, Encrypt & Decrypt : RSA
 */
public abstract class DefaultChannelAuthenticator implements ChannelAuthenticator {

	private static final Logger logger = LoggerFactory.getLogger(DefaultChannelAuthenticator.class);

	@Override
	public boolean isVerify(String data, String signature) {
		try {
			Signature verifier = Signature.getInstance("SHA256withRSA");
			verifier.initVerify(getPublicKey());
			verifier.update(data.getBytes(StandardCharsets.UTF_8));
			return verifier.verify(Base64.getDecoder().decode(signature.getBytes(StandardCharsets.UTF_8)));
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
		}
		return false;
	}

	@SneakyThrows
	@Override
	public String generateSignature(String data) {
		Signature rsa = Signature.getInstance("SHA256withRSA");
		rsa.initSign(getPrivateKey());
		rsa.update(data.getBytes());
		return Base64.getEncoder().encodeToString(rsa.sign());
	}

	@SneakyThrows
	@Override
	public String encrypt(String data) {
		Cipher cipher = Cipher.getInstance("RSA");
		cipher.init(Cipher.ENCRYPT_MODE, getPublicKey());
		return Base64.getEncoder().encodeToString(cipher.doFinal(data.getBytes(StandardCharsets.UTF_8)));
	}

	@SneakyThrows
	@Override
	public String decrypt(String encryptedData) {
		Cipher cipher = Cipher.getInstance("RSA");
		cipher.init(Cipher.DECRYPT_MODE, getPrivateKey());
		return new String(cipher.doFinal(Base64.getDecoder().decode(encryptedData)), StandardCharsets.UTF_8);
	}

	@Override
	public String generateChecksum(String data) {
		return DigestUtils.md5Hex(data + getSecretKey()).toUpperCase();
	}

	@Override
	public boolean isVerifyRequest(String data, String signature) {
		try {
			Signature verifier = Signature.getInstance("SHA256withRSA");
			verifier.initVerify(getMerchantPublicKey());
			verifier.update(data.getBytes(StandardCharsets.UTF_8));
			return verifier.verify(Base64.getDecoder().decode(signature.getBytes(StandardCharsets.UTF_8)));
		} catch (Exception e) {
			logger.error(e.getMessage(), e);
		}
		return false;
	}

	@SneakyThrows
	@Override
	public String generateResponseSignature(String data) {
		Signature rsa = Signature.getInstance("SHA256withRSA");
		rsa.initSign(getMerchantPrivateKey());
		rsa.update(data.getBytes());
		return Base64.getEncoder().encodeToString(rsa.sign());
	}

	protected long getValidPeriod() {
		return 60000;
	}

	protected abstract String getSecretKey();

	protected abstract PublicKey getPublicKey();

	protected abstract PrivateKey getPrivateKey();

	protected abstract PublicKey getMerchantPublicKey();

	protected abstract PrivateKey getMerchantPrivateKey();

}
