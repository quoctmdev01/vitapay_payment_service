package vn.paytech.payment.utils;

import java.io.InputStream;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

import org.apache.commons.io.IOUtils;
import org.springframework.core.io.ClassPathResource;

import lombok.SneakyThrows;

public class DigestUtils {

	// Get RSA PKCS8 private key
	@SneakyThrows
	public static PrivateKey getPrivateKeyByPath(String path) {
		try (InputStream is = new ClassPathResource(path).getInputStream()) {
			return getPrivateKey(new String(IOUtils.toByteArray(is)));
		}
	}

	@SneakyThrows
	public static PrivateKey getPrivateKey(String key) {
		byte[] privateKeyBytes = Base64.getDecoder().decode(key.replaceAll("\\r?\\n", ""));
		KeyFactory factory = KeyFactory.getInstance("RSA");
		PrivateKey privateKey = factory.generatePrivate(new PKCS8EncodedKeySpec(privateKeyBytes));
		return privateKey;
	}

	// Get RSA PKCS8 private key
	@SneakyThrows
	public static PublicKey getPublicKeyByPath(String path) {
		try (InputStream is = new ClassPathResource(path).getInputStream()) {
			return getPublicKey(new String(IOUtils.toByteArray(is)));
		}
	}

	@SneakyThrows
	public static PublicKey getPublicKey(String key) {
		byte[] publicKeyBytes = Base64.getDecoder().decode(key.replaceAll("\\r?\\n", ""));
		KeyFactory factory = KeyFactory.getInstance("RSA");
		PublicKey publicKey = factory.generatePublic(new X509EncodedKeySpec(publicKeyBytes));
		return publicKey;
	}

}
