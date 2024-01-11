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

public class DigestUtils {

	// Get RSA PKCS8 private key
	public static PrivateKey getPrivateKeyByPath(String path) throws Exception {
		try (InputStream is = new ClassPathResource(path).getInputStream()) {
			return getPrivateKey(new String(IOUtils.toByteArray(is)));
		}
	}

	public static PrivateKey getPrivateKey(String key) throws Exception {
		byte[] privateKeyBytes = Base64.getDecoder().decode(key.replaceAll("\\r?\\n", ""));
		KeyFactory factory = KeyFactory.getInstance("RSA");
		PrivateKey privateKey = factory.generatePrivate(new PKCS8EncodedKeySpec(privateKeyBytes));
		return privateKey;
	}

	// Get RSA PKCS8 private key
	public static PublicKey getPublicKeyByPath(String path) throws Exception {
		try (InputStream is = new ClassPathResource(path).getInputStream()) {
			return getPublicKey(new String(IOUtils.toByteArray(is)));
		}
	}

	public static PublicKey getPublicKey(String key) throws Exception {
		byte[] publicKeyBytes = Base64.getDecoder().decode(key.replaceAll("\\r?\\n", ""));
		KeyFactory factory = KeyFactory.getInstance("RSA");
		PublicKey publicKey = factory.generatePublic(new X509EncodedKeySpec(publicKeyBytes));
		return publicKey;
	}

}
