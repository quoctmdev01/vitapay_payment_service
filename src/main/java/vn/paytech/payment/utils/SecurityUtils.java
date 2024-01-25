package vn.paytech.payment.utils;

import java.io.IOException;
import java.io.InputStream;
import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.InvalidKeyException;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.security.SignatureException;
import java.security.spec.EncodedKeySpec;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.regex.Pattern;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import javax.xml.bind.DatatypeConverter;

import org.apache.commons.codec.binary.Base64;
import org.apache.commons.io.IOUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SecurityUtils {

	static Logger log = LoggerFactory.getLogger(SecurityUtils.class);

	static java.util.Base64.Encoder encoder = java.util.Base64.getEncoder();
	static java.util.Base64.Decoder decoder = java.util.Base64.getDecoder();

	static final String BEGIN_END_PATTERN = "(?m)(?s)^---*BEGIN.*---*$(.*)^---*END.*---*$.*";

	public static PrivateKey getPrivateKey(String keyName)
			throws NoSuchAlgorithmException, InvalidKeySpecException, IOException {
		log.info("getPrivateKey " + keyName);
		final InputStream inputStream = SecurityUtils.class.getClassLoader().getResourceAsStream(keyName + ".key");
		byte[] privKeyBytes = null;
		try {
			privKeyBytes = IOUtils.toByteArray(inputStream);
			log.info("privKeyBytes " + privKeyBytes);
		} catch (Exception e) {
			e.printStackTrace();
		}

		String keyString = new String(privKeyBytes);

		Pattern parse = Pattern.compile(BEGIN_END_PATTERN);
		String keyBody = parse.matcher(keyString).replaceFirst("$1").replace("\n", "");
		log.info("privKeyBytes " + privKeyBytes);

		KeyFactory factory = KeyFactory.getInstance("RSA");
		EncodedKeySpec privKeySpec = new PKCS8EncodedKeySpec(Base64.decodeBase64(keyBody.getBytes()));
		log.info("privKeyBytes " + privKeyBytes);
		return factory.generatePrivate(privKeySpec);
	}

	public static PublicKey getPublicKey(String keyName) throws IOException, GeneralSecurityException {

		final InputStream inputStream = SecurityUtils.class.getClassLoader().getResourceAsStream(keyName + ".pub");
		byte[] privKeyBytes = null;
		try {
			privKeyBytes = IOUtils.toByteArray(inputStream);
		} catch (final IOException e) {
			e.printStackTrace();
		}

		String keyString = new String(privKeyBytes);
		Pattern parse = Pattern.compile(BEGIN_END_PATTERN);
		String keyBody = parse.matcher(keyString).replaceFirst("$1").replace("\n", "").replaceAll("\r", "");

		byte[] decodeKey = decoder.decode(keyBody.getBytes());
		/* Generate public key. */
		X509EncodedKeySpec ks = new X509EncodedKeySpec(decodeKey);
		KeyFactory kf = KeyFactory.getInstance("RSA");
		PublicKey pubKey = kf.generatePublic(ks);

		return pubKey;

	}

	/**
	 * PK_Sign((Body))
	 * 
	 * @param data
	 * @param privateKey
	 * @return
	 * @throws NoSuchAlgorithmException
	 * @throws InvalidKeyException
	 * @throws SignatureException
	 */
	public static String sign(String data, PrivateKey privateKey, String algorithm)
			throws NoSuchAlgorithmException, InvalidKeyException, SignatureException {
		Signature sig = Signature.getInstance(algorithm);
		sig.initSign(privateKey);
		sig.update(data.getBytes());
		byte[] signatureBytes = sig.sign();
		String signature = Base64.encodeBase64String(signatureBytes);
		return signature;
	}

	public static boolean verifySign(String data, String signature, PublicKey publicKey, String algorithm)
			throws NoSuchAlgorithmException, InvalidKeyException, SignatureException, UnsupportedEncodingException {
		byte[] input = data.getBytes(StandardCharsets.UTF_8);
		byte[] signatureBytes = Base64.decodeBase64(signature);
		Signature sig = Signature.getInstance(algorithm);

		sig.initVerify(publicKey);
		sig.update(input);

		return sig.verify(signatureBytes);
	}

	public static String encryptTripleDes(String message, String password) throws Exception {

		final SecretKey key = new SecretKeySpec(password.getBytes(StandardCharsets.US_ASCII), "DESede");
		final Cipher cipher = Cipher.getInstance("DESede/ECB/PKCS7Padding");
		cipher.init(Cipher.ENCRYPT_MODE, key);

		final byte[] plainTextBytes = message.getBytes(StandardCharsets.US_ASCII);
		final byte[] cipherText = cipher.doFinal(plainTextBytes);
		final String encodedCipherText = Base64.encodeBase64String(cipherText);

		return encodedCipherText;
	}

	public static String decryptTripleDes(String message, String password) throws Exception {
		final SecretKey key = new SecretKeySpec(password.getBytes(), "DESede");
		final Cipher cipher = Cipher.getInstance("DESede/ECB/PKCS7Padding");
		cipher.init(Cipher.DECRYPT_MODE, key);

		final byte[] encData = Base64.decodeBase64(message);
		final byte[] plainText = cipher.doFinal(encData);

		return new String(plainText, StandardCharsets.UTF_8);
	}

	public static String md5(String stringToHash) {
		try {
			MessageDigest messageDigest = MessageDigest.getInstance("MD5");
			messageDigest.update(stringToHash.getBytes());
			byte[] digiest = messageDigest.digest();
			String hashedOutput = DatatypeConverter.printHexBinary(digiest);
			return hashedOutput;
		} catch (Exception e) {
			// TODO: handle exception
			return null;
		}
	}

	public static String sha256(String data) throws NoSuchAlgorithmException {
		log.info("sha256Generate: " + data);
		MessageDigest digest = MessageDigest.getInstance("SHA-256");
		byte[] encodedhash = digest.digest(data.getBytes(StandardCharsets.UTF_8));
		StringBuffer hexString = new StringBuffer();
		for (int i = 0; i < encodedhash.length; i++) {
			String hex = Integer.toHexString(0xff & encodedhash[i]);
			if (hex.length() == 1)
				hexString.append('0');
			hexString.append(hex);
		}
		return hexString.toString();
	}
}
